# Included weights and data

The offline starter uses Hugging Face SmolLM2-135M-Instruct under Apache License 2.0. The Q4_K_M conversion is by bartowski. SYNBIOS uses the unchanged GGUF file. The model is small, works best with short English messages and can produce incorrect, biased or unrelated answers.

- https://huggingface.co/HuggingFaceTB/SmolLM2-135M-Instruct
- https://huggingface.co/bartowski/SmolLM2-135M-Instruct-GGUF
- SHA-256 2e8040ceae7815abe0dcb3540b9995eaa1fa0d2ca9e797d0a635ae4433c68c2d

The English semantic search dictionary is derived from Stanford GloVe 6B (Wikipedia 2014 and Gigaword 5), Jeffrey Pennington, Richard Socher and Christopher Manning, 2014. The gensim-data distribution lists the Open Data Commons Public Domain Dedication and License. The app uses 50,000 filtered words with 50 signed bytes per word. Run scripts/pack_embeddings.py to reproduce the conversion.

- https://nlp.stanford.edu/projects/glove/
- https://github.com/piskvorky/gensim-data/releases/download/glove-wiki-gigaword-50/glove-wiki-gigaword-50.gz
- https://opendatacommons.org/licenses/pddl/1-0/

llama.cpp b6500 and its vendored licenses accompany this project. Android JSON is used in host tests and the desktop companion. See tests/lib for its license and attribution.
