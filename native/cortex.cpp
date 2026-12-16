// SYNBIOS CORTEX. One private child per active owner, immutable model only.
// All integers on the pipe are big endian. No network listener, filesystem log or prompt argv.
#include "llama.h"
#include <arpa/inet.h>
#include <algorithm>
#include <cstdint>
#include <csignal>
#include <cstdio>
#include <cstdlib>
#include <memory>
#include <string>
#include <unistd.h>
#include <vector>

static bool fetch(uint32_t &n) {
    uint32_t x;
    if (fread(&x, sizeof(x), 1, stdin) != 1) return false;
    n = ntohl(x);
    return true;
}
static void sendInt(int32_t n) {
    const uint32_t net = htonl(static_cast<uint32_t>(n));
    if (fwrite(&net, sizeof(net), 1, stdout) != 1) std::_Exit(20);
}
static void flush() { if (fflush(stdout) != 0) std::_Exit(21); }

constexpr uint32_t window = 2048;
// Negative means an explicit error frame. -1 is safe to retry with less history.
static int infer(llama_model *model, const std::string &prompt, uint32_t limit, int &emitted) {
    const llama_vocab *vocab = llama_model_get_vocab(model);
    std::vector<llama_token> tokens(window);
    const bool chatml = prompt.rfind("<|system|>\n", 0) == 0;
    const int n = llama_tokenize(vocab, prompt.data(), int(prompt.size()), tokens.data(), int(tokens.size()), !chatml, chatml);
    if (n < 0 || n + limit > window) return -1;
    if (!n) return -2;
    auto settings = llama_context_default_params();
    settings.n_ctx = window;
    settings.n_batch = 256;
    settings.n_ubatch = 128;
    // A single x86 emulator worker avoids oversubscribing software-emulated cores.
#if defined(__ANDROID__) && defined(__x86_64__)
    settings.n_threads = settings.n_threads_batch = 1;
#else
    settings.n_threads = settings.n_threads_batch = 4;
#endif
    settings.no_perf = true;
    using Context = std::unique_ptr<llama_context, decltype(&llama_free)>;
    using Sampler = std::unique_ptr<llama_sampler, decltype(&llama_sampler_free)>;
    Context ctx(llama_init_from_model(model, settings), llama_free);
    if (!ctx) return -2;
    Sampler sampler(llama_sampler_chain_init(llama_sampler_chain_default_params()), llama_sampler_free);
    if (!sampler) return -2;
    llama_sampler_chain_add(sampler.get(), llama_sampler_init_top_k(40));
    llama_sampler_chain_add(sampler.get(), llama_sampler_init_top_p(0.92f, 1));
    llama_sampler_chain_add(sampler.get(), llama_sampler_init_temp(0.7f));
    llama_sampler_chain_add(sampler.get(), llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
    for (int i=0; i<n; i+=256) {
        if (llama_decode(ctx.get(), llama_batch_get_one(tokens.data()+i, std::min(n-i,256))) != 0) return -2;
    }
    std::vector<char> piece(1024);
    for (uint32_t i=0; i<limit; ++i) {
        llama_token token = llama_sampler_sample(sampler.get(), ctx.get(), -1);
        if (llama_vocab_is_eog(vocab, token)) break;
        int bytes = llama_token_to_piece(vocab,token,piece.data(),int(piece.size()),0,false);
        if (bytes<0 && bytes>=-65536) {
            piece.resize(-bytes);
            bytes = llama_token_to_piece(vocab,token,piece.data(),int(piece.size()),0,false);
        }
        if (bytes<0) return -2;
        if (bytes>0) {
            sendInt(bytes);
            if (fwrite(piece.data(),1,bytes,stdout)!=size_t(bytes)) std::_Exit(22);
            flush();
        }
        ++emitted;
        if (i+1<limit && llama_decode(ctx.get(),llama_batch_get_one(&token,1))!=0) return -2;
    }
    return n;  // Destroys the sampler and full context before acknowledging completion.
}
int main(int argc, char **argv) {
    if (argc!=2) return 2;
    alarm(310);
    llama_log_set([](ggml_log_level,const char*,void*){}, nullptr);
    llama_backend_init();
    auto opts=llama_model_default_params();
    opts.n_gpu_layers=0;
    opts.use_mmap=true;
    llama_model *model=llama_model_load_from_file(argv[1],opts);
    if (!model || llama_model_has_encoder(model)) { sendInt(-2); flush(); return 3; }
    sendInt(0x53594231); sendInt(getpid()); flush();
    int serial=0;
    while (true) {
        // Pipe EOF on parent exit. Bound idle lifetime even if the parent is suspended.
        alarm(180);
        uint32_t limit=0, bytes=0;
        if (!fetch(limit) || !limit) break;
        alarm(310);
        if (!fetch(bytes) || !bytes || bytes>262144 || limit>256) return 4;
        std::string prompt(bytes,0);
        if (fread(&prompt[0],1,bytes,stdin)!=bytes) return 5;
        int emitted=0;
        int count=infer(model,prompt,limit,emitted);
        if (count<0) {
            sendInt(count); flush();
            if (count==-1) continue;
            return 6;
        }
        sendInt(0); sendInt(count); sendInt(emitted); sendInt(++serial); flush();
    }
    llama_model_free(model);
    llama_backend_free();
    return 0;
}
