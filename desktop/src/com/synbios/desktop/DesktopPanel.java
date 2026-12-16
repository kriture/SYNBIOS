package com.synbios.desktop;

import com.synbios.companion.*;
import org.json.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.function.Consumer;

/** Desktop companion shell; all filesystem, KDF and inference work is off the EDT. */
public final class DesktopPanel extends JPanel {
    private static final long serialVersionUID=1L;
    private static final Color BG=new Color(13,17,31),SURFACE=new Color(25,30,49),INK=new Color(229,231,246),ACCENT=new Color(181,138,255);
    interface Backend {String reply(String route,String model,int port,String owner,JSONArray messages)throws Exception;}
    interface Task<T>{T run()throws Exception;}
    final JTextArea transcript=area(false),input=area(true),notes=area(false),note=area(true),garden=area(false);
    final JComboBox<String> scene=new JComboBox<>(Habitat.SCENES);
    final JButton[] gardenActions={button("Tend"),button("Play"),button("Explore"),button("Advance round"),button("Start / pause"),button("Set scene"),button("Refresh clock")};
    final JButton host=button("Host exchange"),connect=button("Connect"),receipts=button("Received snapshots");
    final JTextArea assetStatus=area(false),beliefStatus=area(false),localResult=area(false);
    final JTabbedPane noesisTabs=new JTabbedPane();
    final JButton[] beliefButtons={button("Add hypothesis"),button("Record evidence"),button("Retract evidence"),button("Preview / save review")};
    final JButton[] assetButtons={button("Import companion OBJ"),button("Import familiar OBJ"),button("Reset companion"),button("Reset familiar")};
    final JTabbedPane tabs=new JTabbedPane();
    final JButton send=button("Send"),addNote=button("Save note");
    private final JButton create=button("New identity"),open=button("Open vault"),restore=button("Import Mobile backup"),export=button("Export Mobile backup"),lock=button("Lock identity");
    final JCheckBox attachNotes=new JCheckBox("Use relevant saved notes");
    final JComboBox<String> route;
    final JTextField model=new JTextField("synbios-starter",15),port=new JTextField("11434",5);
    final JLabel title=new JLabel("SYNBIOS  ⟐"),identity=new JLabel("Identity locked"),status=new JLabel("Open or create an encrypted identity.");
    private final AvatarCanvas avatar=new AvatarCanvas();
    private final Backend backend;
    private DesktopVault vault;
    private boolean busy;

    DesktopPanel(Backend backend,boolean nativeAvailable){
        this.backend=backend;
        route=new JComboBox<>(nativeAvailable?new String[]{"Offline starter","Local Ollama"}:new String[]{"Local Ollama"});
        route.setBackground(SURFACE);route.setForeground(INK);
        for(JTextField field:new JTextField[]{model,port}){
            field.setBackground(SURFACE);field.setForeground(INK);field.setCaretColor(ACCENT);
            field.setDisabledTextColor(new Color(149,151,174));
        }
        model.getAccessibleContext().setAccessibleName("Local model name");
        port.getAccessibleContext().setAccessibleName("Loopback port");
        input.getAccessibleContext().setAccessibleName("Conversation message");
        note.getAccessibleContext().setAccessibleName("New memory note");
        input.setToolTipText("Write a message for the local model");note.setToolTipText("Write a private memory note");
        setBackground(BG);setForeground(INK);setLayout(new BorderLayout(16,16));setBorder(new EmptyBorder(20,20,16,20));
        JPanel top=panel(new BorderLayout(14,8));
        title.setFont(new Font(Font.SANS_SERIF,Font.BOLD,24));title.setForeground(INK);
        identity.putClientProperty("html.disable",Boolean.TRUE);identity.setForeground(ACCENT);identity.setFont(new Font(Font.SANS_SERIF,Font.BOLD,15));
        JPanel heading=panel(new GridLayout(2,1,0,3));heading.add(title);heading.add(identity);
        top.add(heading,BorderLayout.WEST);
        JPanel actions=panel(new GridLayout(2,3,6,6));
        for(JButton b:new JButton[]{create,open,restore,export,lock})actions.add(b);
        add(top,BorderLayout.NORTH);

        JPanel sidebar=panel(new BorderLayout(0,14));sidebar.setPreferredSize(new Dimension(322,420));
        avatar.setPreferredSize(new Dimension(320,235));sidebar.add(avatar,BorderLayout.NORTH);
        JPanel config=panel(new GridBagLayout());config.setBorder(new EmptyBorder(4,8,12,8));
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.gridy=0;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;g.anchor=GridBagConstraints.NORTHWEST;g.insets=new Insets(5,2,5,2);
        for(Component element:new Component[]{label("Inference"),route,label("Ollama model"),model,label("Loopback port"),port,attachNotes}){
            config.add(element,g);g.gridy++;
        }
        JLabel privacy=label("<html>Only 127.0.0.1 is contacted in Ollama mode. Notes are excluded unless selected.</html>");
        privacy.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,12));config.add(privacy,g);g.gridy++;g.weighty=1;config.add(Box.createVerticalGlue(),g);
        attachNotes.setBackground(BG);attachNotes.setForeground(INK);
        add(sidebar,BorderLayout.WEST);

        UIManager.put("TabbedPane.selected",new Color(54,47,85));
        UIManager.put("TabbedPane.contentAreaColor",SURFACE);
        tabs.setForeground(INK);tabs.setBackground(SURFACE);
        tabs.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI(){
            @Override protected void paintTabBackground(Graphics g,int placement,int index,int x,int y,int w,int h,boolean selected){
                g.setColor(selected?new Color(63,47,95):SURFACE);g.fillRect(x,y,w,h);
            }
            @Override protected void paintTabBorder(Graphics g,int placement,int index,int x,int y,int w,int h,boolean selected){
                g.setColor(selected?ACCENT:new Color(54,58,86));g.drawRect(x,y,w-1,h-1);
            }
        });
        JPanel vita=panel(new BorderLayout(0,12));vita.setBorder(new EmptyBorder(12,10,10,10));
        vita.add(scroll(transcript),BorderLayout.CENTER);
        JPanel compose=panel(new BorderLayout(10,0));input.setRows(3);compose.add(scroll(input),BorderLayout.CENTER);compose.add(send,BorderLayout.EAST);
        vita.add(compose,BorderLayout.SOUTH);
        JPanel noesis=panel(new BorderLayout(0,12));noesis.setBorder(new EmptyBorder(12,10,10,10));
        noesis.add(scroll(notes),BorderLayout.CENTER);
        JPanel write=panel(new BorderLayout(10,0));note.setRows(3);write.add(scroll(note),BorderLayout.CENTER);write.add(addNote,BorderLayout.EAST);
        noesis.add(write,BorderLayout.SOUTH);
        JPanel eden=panel(new BorderLayout(0,12));eden.setBorder(new EmptyBorder(12,10,10,10));
        eden.add(scroll(garden),BorderLayout.CENTER);
        JPanel tools=panel(new GridLayout(0,3,6,6));
        scene.setBackground(SURFACE);scene.setForeground(INK);scene.getAccessibleContext().setAccessibleName("Habitat scene");
        tools.add(scene);
        for(JButton b:gardenActions)tools.add(b);
        for(JButton b:new JButton[]{host,connect,receipts})tools.add(b);
        eden.add(tools,BorderLayout.SOUTH);
        JPanel genesis=panel(new BorderLayout(8,12));genesis.setBorder(new EmptyBorder(16,12,12,12));
        genesis.add(label("<html>Open or create an encrypted identity on this computer. Import a Mobile backup as a separate copy. Lock the identity when finished.</html>"),BorderLayout.NORTH);
        JPanel identityControls=panel(new BorderLayout(0,14));identityControls.add(actions,BorderLayout.NORTH);
        JPanel models=panel(new BorderLayout(0,8));JLabel modelHeading=label("Custom 3D models");
        modelHeading.setFont(new Font(Font.SANS_SERIF,Font.BOLD,16));models.add(modelHeading,BorderLayout.NORTH);
        JPanel modelActions=panel(new GridLayout(2,2,6,6));for(JButton b:assetButtons)modelActions.add(b);
        models.add(modelActions,BorderLayout.SOUTH);assetStatus.setRows(3);models.add(scroll(assetStatus),BorderLayout.CENTER);
        identityControls.add(models,BorderLayout.CENTER);genesis.add(identityControls,BorderLayout.CENTER);
        for(int i=0;i<assetButtons.length;i++){final int action=i;assetButtons[i].addActionListener(e->chooseAsset(action));}
        JPanel beliefs=panel(new BorderLayout(0,8));beliefs.add(scroll(beliefStatus),BorderLayout.CENTER);
        JPanel beliefActions=panel(new GridLayout(2,2,6,6));for(JButton b:beliefButtons)beliefActions.add(b);
        beliefs.add(beliefActions,BorderLayout.SOUTH);
        noesisTabs.addTab("Notes",noesis);noesisTabs.addTab("Evidence & beliefs",beliefs);noesisTabs.addTab("Local lookup",scroll(localResult));
        noesisTabs.setForeground(INK);noesisTabs.setBackground(SURFACE);
        noesisTabs.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI(){
            @Override protected void paintTabBackground(Graphics g,int placement,int index,int x,int y,int w,int h,boolean selected){
                g.setColor(selected?new Color(63,47,95):SURFACE);g.fillRect(x,y,w,h);
            }
            @Override protected void paintTabBorder(Graphics g,int placement,int index,int x,int y,int w,int h,boolean selected){
                g.setColor(selected?ACCENT:new Color(54,58,86));g.drawRect(x,y,w-1,h-1);
            }
        });
        for(int i=0;i<beliefButtons.length;i++){final int action=i;beliefButtons[i].addActionListener(e->beliefDialog(action));}
        tabs.addTab("VITA",vita);tabs.addTab("NOESIS",noesisTabs);tabs.addTab("EDEN",eden);tabs.addTab("NEXUS",config);tabs.addTab("GENESIS",genesis);
        tabs.setSelectedIndex(4);add(tabs,BorderLayout.CENTER);
        for(int i=0;i<gardenActions.length;i++){final int action=i;gardenActions[i].addActionListener(e->changeGarden(action));}
        host.addActionListener(e->hostExchange());connect.addActionListener(e->connectExchange());receipts.addActionListener(e->showReceipts());
        status.setForeground(INK);status.setBorder(new EmptyBorder(8,0,0,0));add(status,BorderLayout.SOUTH);

        send.addActionListener(e->send());addNote.addActionListener(e->saveNote());lock.addActionListener(e->lock());
        create.addActionListener(e->create());open.addActionListener(e->open());restore.addActionListener(e->restore());export.addActionListener(e->export());
        route.addActionListener(e->controls());
        controls();
    }
    private static JPanel panel(LayoutManager layout){JPanel p=new JPanel(layout);p.setBackground(BG);return p;}
    private static JLabel label(String text){JLabel l=new JLabel(text);l.setForeground(INK);return l;}
    private static JButton button(String text){JButton b=new JButton(text);b.setBackground(SURFACE);b.setForeground(INK);b.setFont(new Font(Font.SANS_SERIF,Font.BOLD,13));b.setFocusPainted(true);b.setMargin(new Insets(9,12,9,12));return b;}
    private static JTextArea area(boolean edit){
        JTextArea a=new JTextArea();a.setEditable(edit);a.setLineWrap(true);a.setWrapStyleWord(true);
        a.setBackground(SURFACE);a.setForeground(INK);a.setCaretColor(ACCENT);a.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,15));
        a.setBorder(new EmptyBorder(12,12,12,12));return a;
    }
    private static JScrollPane scroll(Component c){JScrollPane s=new JScrollPane(c);s.setBorder(BorderFactory.createLineBorder(new Color(54,58,86)));return s;}
    boolean isBusy(){return busy;}
    private void controls(){
        boolean active=vault!=null&&!busy,available=vault==null&&!busy;
        create.setEnabled(available);open.setEnabled(available);restore.setEnabled(available);
        export.setEnabled(active);lock.setEnabled(active);send.setEnabled(active);addNote.setEnabled(active);
        input.setEnabled(active);note.setEnabled(active);attachNotes.setEnabled(active);route.setEnabled(active);
        for(JButton b:gardenActions)b.setEnabled(active);
        for(JButton b:assetButtons)b.setEnabled(active);
        for(JButton b:beliefButtons)b.setEnabled(active);
        scene.setEnabled(active);host.setEnabled(active);connect.setEnabled(active);receipts.setEnabled(active);
        boolean ollama="Local Ollama".equals(route.getSelectedItem());
        model.setEnabled(active&&ollama);port.setEnabled(active&&ollama);
    }
    private <T> void work(String label,Task<T> action,Consumer<T> success){
        if(busy)return;
        busy=true;status.setText(label);controls();avatar.thinking=true;
        new SwingWorker<T,Void>(){
            @Override protected T doInBackground()throws Exception{return action.run();}
            @Override protected void done(){
                try{success.accept(get());}
                catch(Exception e){
                    // Never echo raw exceptions, vault contents, paths or model output into logs.
                    status.setText("Operation failed. Check the selected file, password, local backend or available space. Your draft is retained.");
                }finally{busy=false;avatar.thinking=false;controls();}
            }
        }.execute();
    }
    void attach(DesktopVault next){
        if(vault!=null)throw new IllegalStateException("Lock the current identity first.");
        vault=next;attachNotes.setSelected(false);input.setText("");note.setText("");
        refresh();tabs.setSelectedIndex(0);controls();
    }
    private void refresh(){
        avatar.assets(null);assetStatus.setText("Built-in models");beliefStatus.setText("");
        try{
            JSONObject a=vault.snapshot();String name=a.getString("name");
            identity.setText(name);avatar.name=name;
            JSONArray chat=a.getJSONArray("chat");StringBuilder history=new StringBuilder();
            int first=Math.max(0,chat.length()-80);
            if(first>0)history.append("Earlier messages retained in encrypted backup.\n\n");
            for(int i=first;i<chat.length();i++){
                JSONObject turn=chat.getJSONObject(i);
                history.append("user".equals(turn.getString("role"))?"You":name).append("   ·   ")
                    .append(turn.getString("content")).append("\n\n");
            }
            transcript.setText(history.toString());transcript.setCaretPosition(transcript.getDocument().getLength());
            JSONArray saved=a.getJSONObject("records").getJSONArray("context");
            StringBuilder memory=new StringBuilder();
            int start=Math.max(0,saved.length()-200);
            if(start>0)memory.append("Earlier notes retained in encrypted backup.\n\n");
            for(int i=start;i<saved.length();i++)memory.append("•  ").append(saved.getString(i)).append("\n\n");
            notes.setText(memory.toString());
            JSONObject records=a.getJSONObject("records");
            JSONArray hypotheses=records.getJSONArray("hypotheses"),evidence=records.getJSONArray("evidence"),ledger=records.getJSONArray("cognitive-revisions");
            StringBuilder review=new StringBuilder("Hypotheses · "+hypotheses.length()+"\n");
            for(int i=Math.max(0,hypotheses.length()-100);i<hypotheses.length();i++){
                JSONObject h=hypotheses.getJSONObject(i);review.append(h.getString("topic")).append(" · ").append(h.getString("claim")).append('\n');
            }
            review.append("\nEvidence · ").append(evidence.length()).append("\n");
            for(int i=Math.max(0,evidence.length()-100);i<evidence.length();i++){
                JSONObject row=evidence.getJSONObject(i);review.append(i+1).append(" · ").append(row.optBoolean("retracted")?"Retracted":row.optBoolean("reviewed")?"Reviewed":"Unreviewed")
                    .append(" · ").append(row.getString("stance")).append(" · ").append(row.getString("claim")).append(" · ").append(row.getString("source")).append('\n');
            }
            review.append("\nSaved revisions · ").append(ledger.length()).append("\n");
            if(ledger.length()>0)review.append(Learning.lookup("/belief",ledger));
            beliefStatus.setText(review.toString());beliefStatus.setCaretPosition(0);
            JSONArray profile=a.getJSONObject("records").getJSONArray("avatar");
            avatar.familiar=profile.optString(0,"Nyx");avatar.accent=profile.optInt(1,0xffb58aff);
            AvatarAssets.Pair pair=AvatarAssets.read(a.getJSONObject("records").getJSONArray("avatar-assets"));
            avatar.assets(pair);assetStatus.setText(pair.summary());avatar.repaint();
            JSONObject h=Habitat.read(a.getJSONObject("records").getJSONArray("habitat"));
            scene.setSelectedIndex(h.getInt("scene"));
            JSONObject residents=h.has("settlement")?h.getJSONObject("settlement"):Settlement.create(0);
            garden.setText(Habitat.summary(h)+"\n\n"+Settlement.summary(residents));garden.setCaretPosition(0);
            status.setText("Encrypted identity unlocked. Local actions ready.");
        }catch(Exception e){status.setText("Could not display this identity.");}
    }
    private void beliefDialog(int action){
        if(vault==null||busy)return;
        if(action==0||action==1){
            JTextField first=new JTextField(30),second=new JTextField(30);
            JPanel form=new JPanel(new GridLayout(0,1,4,4));form.add(new JLabel(action==0?"Topic":"Claim"));form.add(first);
            form.add(new JLabel(action==0?"Competing claim":"Source / observation"));form.add(second);
            JComboBox<String> stance=new JComboBox<>(new String[]{"supports","opposes"});JCheckBox reviewed=new JCheckBox("I reviewed this source / observation");
            if(action==1){form.add(stance);form.add(reviewed);}
            if(JOptionPane.showConfirmDialog(this,form,action==0?"Record hypothesis":"Record evidence",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
            if(action==0)recordHypothesis(first.getText(),second.getText());
            else recordEvidence(first.getText(),second.getText(),(String)stance.getSelectedItem(),reviewed.isSelected());
        }else if(action==2){
            String number=JOptionPane.showInputDialog(this,"Evidence row number to retract");
            if(number==null)return;
            try{
                int index=Integer.parseInt(number.trim())-1;
                if(JOptionPane.showConfirmDialog(this,"Retract this source from future reviews? Existing saved revisions remain unchanged.",
                    "Retract source",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)retractEvidence(index);
            }catch(NumberFormatException e){status.setText("Enter a valid evidence row number.");}
        }else{
            try{
                DesktopVault.Review review=vault.previewReview();JTextArea report=area(false);report.setText(review.report);report.setCaretPosition(0);
                JScrollPane pane=scroll(report);pane.setPreferredSize(new Dimension(520,340));
                if(JOptionPane.showConfirmDialog(this,pane,"Preview reviewed evidence",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION)saveReview(review);
            }catch(Exception e){status.setText("Add a hypothesis before reviewing evidence.");}
        }
    }
    void recordHypothesis(String topic,String claim){
        if(vault==null||busy)return;DesktopVault current=vault;
        work("Saving hypothesis…",()->{current.addHypothesis(topic,claim);return true;},ok->{refresh();status.setText("Hypothesis saved.");});
    }
    void recordEvidence(String claim,String source,String stance,boolean reviewed){
        if(vault==null||busy)return;DesktopVault current=vault;
        work("Saving evidence…",()->{current.recordEvidence(claim,source,stance,reviewed);return true;},ok->{refresh();status.setText("Evidence saved.");});
    }
    void retractEvidence(int index){
        if(vault==null||busy)return;DesktopVault current=vault;
        work("Retracting evidence…",()->{current.retractEvidence(index);return true;},ok->{refresh();status.setText("Evidence retracted; previous reviews retained.");});
    }
    void saveReview(DesktopVault.Review review){
        if(vault==null||busy)return;DesktopVault current=vault;
        work("Saving reviewed evidence…",()->{current.saveReview(review);return true;},ok->{refresh();status.setText("Review saved.");});
    }
    private void chooseAsset(int action){
        if(vault==null||busy)return;
        if(action>=2){
            if(JOptionPane.showConfirmDialog(this,"Remove this identity’s imported model and restore the built-in model?",
                "Reset custom model",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)resetAsset(action-2);
            return;
        }
        JFileChooser chooser=new JFileChooser();chooser.setDialogTitle("Choose a triangulated OBJ you own");
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Data-only OBJ (.obj)","obj"));
        if(chooser.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        if(JOptionPane.showConfirmDialog(this,"Store the geometry encrypted in this identity? No textures or external material files are read. Replaces only the selected model.",
                "Import custom model",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION)importAsset(chooser.getSelectedFile().toPath(),action);
    }
    void importAsset(Path path,int slot){
        if(vault==null||busy)return;DesktopVault current=vault;
        work("Validating and encrypting OBJ…",()->{
            if(!java.nio.file.Files.isRegularFile(path,java.nio.file.LinkOption.NOFOLLOW_LINKS))throw new java.io.IOException("Choose an ordinary OBJ file.");
            try(java.io.InputStream in=java.nio.file.Files.newInputStream(path,java.nio.file.LinkOption.NOFOLLOW_LINKS)){
                current.setAvatarAsset(slot,AvatarAssets.parse(in,()->Thread.currentThread().isInterrupted()));
            }
            return true;
        },ok->{refresh();status.setText("Custom model saved to this identity.");});
    }
    void resetAsset(int slot){
        if(vault==null||busy)return;DesktopVault current=vault;
        work("Restoring built-in model…",()->{current.setAvatarAsset(slot,null);return true;},ok->{refresh();status.setText("Built-in model restored.");});
    }
    private void changeGarden(int action){
        if(vault==null||busy)return;DesktopVault current=vault;
        int selected=action==5?scene.getSelectedIndex():-1;
        work("Saving habitat…",()->{current.garden(selected,action>=5?-1:action,System.currentTimeMillis());return true;},
            ok->{refresh();status.setText("Habitat saved.");});
    }
    private void showReceipts(){
        if(vault==null||busy)return;
        try{JTextArea history=area(false);history.setText(Civitas.history(vault.snapshot().getJSONObject("records").getJSONArray("civitas")));
            JScrollPane pane=scroll(history);pane.setPreferredSize(new Dimension(460,300));JOptionPane.showMessageDialog(this,pane,"CIVITAS · Receipts",JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception e){status.setText("Could not read received snapshots.");}
    }
    private JPanel exchangeForm(JTextField alias,JTextField ip,JTextField portField,JPasswordField code){
        JPanel form=new JPanel(new GridLayout(0,1,4,4));
        form.add(new JLabel("<html>Share only your public alias, simulated habitat, round, supplies and resident energy. No chat, memory, identity ID, or permissions.</html>"));
        form.add(new JLabel("Public alias (not private identity name)"));form.add(alias);
        form.add(new JLabel("Private IPv4 address"));form.add(ip);
        if(portField!=null){form.add(new JLabel("Invitation port"));form.add(portField);form.add(new JLabel("One-use invitation code"));form.add(code);}
        return form;
    }
    private void acceptSnapshot(DesktopVault current,JSONObject incoming){
        if(vault!=current||busy)return;
        try{
            if(JOptionPane.showConfirmDialog(this,Civitas.summary(incoming)+"\n\nSave this snapshot to the encrypted receipt ledger? It will not change your garden.","CIVITAS · Received snapshot",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
            work("Encrypting received snapshot…",()->{current.receiveSnapshot(incoming);return true;},ok->status.setText("Snapshot saved to receipts."));
        }catch(Exception e){status.setText("Invalid snapshot.");}
    }
    private void connectExchange(){
        if(vault==null||busy)return;DesktopVault current=vault;
        JTextField alias=new JTextField(""),ip=new JTextField("127.0.0.1"),p=new JTextField("");JPasswordField invite=new JPasswordField();
        if(JOptionPane.showConfirmDialog(this,exchangeForm(alias,ip,p,invite),"Send public habitat snapshot",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION){invite.setText("");return;}
        char[] chars=invite.getPassword();invite.setText("");String code=new String(chars);Arrays.fill(chars,'\0');
        String address=ip.getText().trim(),name=alias.getText().trim();
        int number;try{number=Integer.parseInt(p.getText().trim());CivitasLink.validateEndpoint(address,number);Civitas.alias(name);}
        catch(Exception e){status.setText("Invalid alias, address or port.");return;}
        work("Exchanging habitat snapshot…",()->{
            try(CivitasLink.Client client=new CivitasLink.Client()){return client.exchange(address,number,code,current.publicSnapshot(name));}
        },incoming->{status.setText("Exchange received. Review before saving.");SwingUtilities.invokeLater(()->acceptSnapshot(current,incoming));});
    }
    private void hostExchange(){
        if(vault==null||busy)return;DesktopVault current=vault;
        JTextField alias=new JTextField(""),ip=new JTextField("127.0.0.1");
        if(JOptionPane.showConfirmDialog(this,exchangeForm(alias,ip,null,null),"Host one public habitat exchange",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        CivitasLink.Host opened=null;
        try{
            opened=new CivitasLink.Host(ip.getText().trim(),current.publicSnapshot(alias.getText().trim()));
            final CivitasLink.Host invitation=opened;
            JDialog dialog=new JDialog(SwingUtilities.getWindowAncestor(this),"CIVITAS · One-use invitation",Dialog.ModalityType.APPLICATION_MODAL);
            JPanel form=new JPanel(new GridLayout(0,1,8,8));form.setBorder(new EmptyBorder(16,16,16,16));
            form.add(new JLabel("Share this code privately with the person you invited. Expires in 2 minutes."));
            form.add(new JLabel("Address: "+ip.getText().trim()+"  Port: "+invitation.port()));
            JTextField code=new JTextField(invitation.code(),43);code.setEditable(false);form.add(code);
            JButton cancel=button("Cancel invitation");form.add(cancel);dialog.setContentPane(form);
            dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            Runnable stop=()->{try{invitation.close();}catch(Exception ignored){}code.setText("");dialog.dispose();};
            cancel.addActionListener(e->stop.run());dialog.addWindowListener(new WindowAdapter(){@Override public void windowClosing(WindowEvent e){stop.run();}});
            work("Waiting for one invited peer…",invitation::await,incoming->{stop.run();status.setText("Exchange received. Review before saving.");SwingUtilities.invokeLater(()->acceptSnapshot(current,incoming));});
            // A separate timer also closes the modal after errors and expiry.
            Timer timer=new Timer(200,e->{if(!busy)stop.run();});timer.start();
            dialog.pack();dialog.setLocationRelativeTo(this);dialog.setVisible(true);timer.stop();
        }catch(Exception e){if(opened!=null)try{opened.close();}catch(Exception ignored){}status.setText("Could not host. Check alias and private address.");}
    }
    private static final class ChatResult {final boolean lookup;final String text;ChatResult(boolean l,String t){lookup=l;text=t;}}
    private void send(){
        if(vault==null||busy)return;String question=input.getText().trim(),selected=(String)route.getSelectedItem();
        String m=model.getText().trim(),portValue=port.getText().trim();
        try{DesktopVault.validateText(question,4000);}
        catch(Exception e){status.setText("Enter a valid message.");return;}
        DesktopVault current=vault;boolean useNotes=attachNotes.isSelected();
        work("Checking local context…",()->{
            JSONObject snapshot=current.snapshot();String owner=current.identityId();
            String lookup=DesktopModel.lookup(snapshot,owner,question);
            if(lookup!=null)return new ChatResult(true,lookup);
            int p="Local Ollama".equals(selected)?Integer.parseInt(portValue):11434;
            JSONArray messages=DesktopModel.messages(snapshot,question,useNotes);
            String reply=backend.reply(selected,m,p,owner,messages);
            current.exchange(question,reply);return new ChatResult(false,reply);
        },result->{input.setText("");if(result.lookup){
                localResult.setText(result.text);localResult.setCaretPosition(0);tabs.setSelectedIndex(1);noesisTabs.setSelectedIndex(2);
                status.setText("Local lookup complete. Nothing sent to a model.");
            }else{refresh();avatar.rewardTime=System.currentTimeMillis();status.setText("Reply saved to the encrypted identity.");}});
    }
    private void saveNote(){
        if(vault==null||busy)return;String value=note.getText().trim();DesktopVault current=vault;
        try{DesktopVault.validateText(value,4000);}catch(Exception e){status.setText("Enter a note of 1–4000 characters.");return;}
        work("Encrypting note…",()->{current.addNote(value);return true;},ok->{note.setText("");refresh();status.setText("Note saved.");});
    }
    private Path choose(boolean save,String description){
        JFileChooser c=new JFileChooser();c.setDialogTitle(description);
        return (save?c.showSaveDialog(this):c.showOpenDialog(this))==JFileChooser.APPROVE_OPTION?c.getSelectedFile().toPath():null;
    }
    private char[] password(String label,boolean verify){
        JPasswordField first=new JPasswordField(24),again=new JPasswordField(24);
        JPanel form=new JPanel(new GridLayout(0,1,0,4));form.add(new JLabel(label));form.add(first);
        if(verify){form.add(new JLabel("Repeat passphrase"));form.add(again);}
        if(JOptionPane.showConfirmDialog(this,form,"Encrypted identity",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION){
            first.setText("");again.setText("");return null;
        }
        char[] pass=first.getPassword(),confirmation=again.getPassword();first.setText("");again.setText("");
        boolean valid=pass.length>=12&&(!verify||Arrays.equals(pass,confirmation));Arrays.fill(confirmation,'\0');
        if(!valid){Arrays.fill(pass,'\0');status.setText("Use a matching passphrase of at least 12 characters.");return null;}
        return pass;
    }
    private void create(){
        if(vault!=null||busy)return;String name=JOptionPane.showInputDialog(this,"Identity name","SYNBIOS");if(name==null)return;
        Path file=choose(true,"Create a new encrypted desktop vault (.syd)");if(file==null)return;
        char[] pass=password("New passphrase (12+ characters)",true);if(pass==null)return;
        work("Creating encrypted vault…",()->{try{return DesktopVault.create(file,pass,name);}finally{Arrays.fill(pass,'\0');}},this::attach);
    }
    private void open(){
        if(vault!=null||busy)return;Path file=choose(false,"Open desktop vault");if(file==null)return;
        char[] pass=password("Vault passphrase",false);if(pass==null)return;
        work("Unlocking encrypted vault…",()->{try{return DesktopVault.open(file,pass);}finally{Arrays.fill(pass,'\0');}},this::attach);
    }
    private void restore(){
        if(vault!=null||busy)return;Path file=choose(false,"Select an encrypted Mobile backup (.sv1)");if(file==null)return;
        Path destination=choose(true,"Create a new desktop vault (.syd)");if(destination==null)return;
        char[] source=password("Mobile backup passphrase",false);if(source==null)return;
        char[] pass=password("New desktop passphrase",true);if(pass==null){Arrays.fill(source,'\0');return;}
        work("Importing a separate encrypted copy…",()->{try{return DesktopVault.importMobile(file,source,destination,pass);}
            finally{Arrays.fill(source,'\0');Arrays.fill(pass,'\0');}},this::attach);
    }
    private void export(){
        if(vault==null||busy)return;Path file=choose(true,"Write new encrypted Mobile backup (.sv1)");if(file==null)return;
        char[] pass=password("New backup passphrase",true);if(pass==null)return;
        DesktopVault current=vault;
        work("Exporting encrypted backup…",()->{try{current.exportMobile(file,pass);return true;}finally{Arrays.fill(pass,'\0');}},
            ok->status.setText("Backup exported. Mobile will restore it as a separate identity."));
    }
    boolean lock(){
        if(busy)return false;
        if(vault!=null){try{vault.close();}catch(Exception ignored){status.setText("Identity locked; lock-file cleanup needs attention.");}vault=null;}
        transcript.setText("");notes.setText("");input.setText("");note.setText("");garden.setText("");beliefStatus.setText("");localResult.setText("");noesisTabs.setSelectedIndex(0);attachNotes.setSelected(false);tabs.setSelectedIndex(4);
        identity.setText("Identity locked");avatar.name="SYNBIOS";avatar.familiar="Nyx";avatar.accent=0xffb58aff;avatar.assets(null);avatar.repaint();assetStatus.setText("");
        status.setText("Identity locked. Encrypted file retained.");controls();return true;
    }

    private static final class AvatarCanvas extends JComponent {
        private static final long serialVersionUID=1L;
        private final Embodiment3D mesh=new Embodiment3D(240,144);
        private final BufferedImage pixels=new BufferedImage(240,144,BufferedImage.TYPE_INT_ARGB);
        String name="SYNBIOS",familiar="Nyx";int accent=0xffb58aff;boolean thinking;long rewardTime=-10000;
        private final Timer timer=new Timer(100,e->{if(isShowing())repaint();});
        private float gazeX,gazeY;
        private long attendedAt=-10000;
        AvatarCanvas(){
            MouseMotionAdapter motion=new MouseMotionAdapter(){
                @Override public void mouseMoved(MouseEvent e){track(e);}
                @Override public void mouseDragged(MouseEvent e){track(e);}
                private void track(MouseEvent e){
                    gazeX=Math.max(-1,Math.min(1,e.getX()*2f/Math.max(1,getWidth())-1));
                    gazeY=Math.max(-1,Math.min(1,e.getY()*2f/Math.max(1,getHeight())-1));
                    attendedAt=System.currentTimeMillis();repaint();
                }
            };
            addMouseMotionListener(motion);
            setToolTipText("Move your pointer to turn the companion toward you");
        }
        void assets(AvatarAssets.Pair pair){mesh.assets(pair);gazeX=gazeY=0;attendedAt=-10000;}
        @Override public void addNotify(){super.addNotify();timer.start();}
        @Override public void removeNotify(){timer.stop();super.removeNotify();}
        @Override protected void paintComponent(Graphics g){
            Graphics2D c=(Graphics2D)g.create();int w=getWidth(),h=getHeight();long t=System.currentTimeMillis();
            c.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            c.setPaint(new GradientPaint(0,0,new Color(40,27,72),w,h,new Color(16,22,42)));c.fillRoundRect(0,0,w,h,25,25);
            c.setColor(new Color(104,79,170,110));c.drawOval(w/5,h/9,w*3/5,h*5/8);
            float reward=Math.max(0,1-(t-rewardTime)/1200f);
            int[] frame=mesh.render(t,gazeX,gazeY,AvatarState.attention(t,attendedAt),AvatarState.blink(t),thinking?.2f:.05f,reward,accent);
            pixels.setRGB(0,0,240,144,frame,0,240);
            c.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int rh=Math.min(h-38,Math.round(w*.6f));c.drawImage(pixels,0,4,w,rh,null);
            c.setFont(new Font(Font.SANS_SERIF,Font.BOLD,14));c.setColor(INK);drawClipped(c,name,14,h-20,w/2-15);
            c.setColor(new Color(accent,true));drawClipped(c,familiar,w*2/3,h-20,w/3-10);c.dispose();
        }
        private static void drawClipped(Graphics2D g,String label,int x,int y,int width){Shape old=g.getClip();g.clipRect(x,y-18,Math.max(0,width),22);g.drawString(label,x,y);g.setClip(old);}
    }

    public static void main(String[] args){
        File worker=args.length==2?new File(args[0]):null,modelFile=args.length==2?new File(args[1]):null;
        if(args.length!=0&&args.length!=2){System.err.println("Usage: java -jar SYNBIOS-Desktop.jar [trusted-linux-worker starter.gguf]");return;}
        if(GraphicsEnvironment.isHeadless()){System.err.println("A desktop display is required.");return;}
        SwingUtilities.invokeLater(()->{
            
            UIManager.put("TabbedPane.selected",SURFACE);
            DesktopPanel panel=new DesktopPanel((kind,m,p,owner,messages)->
                "Offline starter".equals(kind)?DesktopModel.nativeStarter(worker,modelFile,owner,messages):DesktopModel.ollama(m,p,messages),worker!=null);
            JFrame frame=new JFrame("SYNBIOS ⟐ Desktop · 2.4.5");
            frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);frame.setContentPane(panel);
            frame.setMinimumSize(new Dimension(980,650));frame.setSize(1250,780);frame.setLocationRelativeTo(null);
            frame.addWindowListener(new WindowAdapter(){@Override public void windowClosing(WindowEvent e){
                if(panel.lock())frame.dispose();else panel.status.setText("Wait for the active local operation to finish before closing.");
            }});frame.setVisible(true);
        });
    }
}
