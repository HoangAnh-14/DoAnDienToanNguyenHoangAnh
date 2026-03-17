package dadt;

import java.io.*;
import java.net.*;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.sql.*;
import java.util.ArrayList;

public class ChatServerFrame extends JFrame {

    private JTextArea txtLog = new JTextArea();

    private DefaultTableModel model =
            new DefaultTableModel(new Object[]{"ID","Người gửi","Nội dung"},0);

    private JTable tblMsg = new JTable(model);

    private JTextField txtSearch = new JTextField(10);

    private JTextField txtAdminInput = new JTextField();

    private JButton btnAdminSend = new JButton("GỬI TIN");

    private ArrayList<PrintWriter> clients = new ArrayList<>();

    public ChatServerFrame() {

        setTitle("QUẢN TRỊ SERVER CHAT");
        setSize(1000,650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10,10));

        JButton btnStart = new JButton("KÍCH HOẠT SERVER");

        btnStart.setBackground(new Color(46,125,50));
        btnStart.setForeground(Color.WHITE);

        add(btnStart,BorderLayout.NORTH);

        txtLog.setEditable(false);

        txtLog.setBackground(new Color(30,30,30));
        txtLog.setForeground(Color.GREEN);

        JPanel pnlLeft = new JPanel(new BorderLayout());

        pnlLeft.add(new JScrollPane(txtLog),BorderLayout.CENTER);

        JPanel pnlAdmin = new JPanel(new BorderLayout());

        pnlAdmin.setBorder(BorderFactory.createTitledBorder("Admin Chat"));

        pnlAdmin.add(txtAdminInput,BorderLayout.CENTER);
        pnlAdmin.add(btnAdminSend,BorderLayout.EAST);

        pnlLeft.add(pnlAdmin,BorderLayout.SOUTH);

        JPanel pnlRight = new JPanel(new BorderLayout());

        JPanel pnlTools = new JPanel();

        JButton btnSearch = new JButton("Tìm");
        JButton btnEdit = new JButton("Sửa");
        JButton btnDel = new JButton("Xóa");

        pnlTools.add(new JLabel("Nội dung"));
        pnlTools.add(txtSearch);
        pnlTools.add(btnSearch);
        pnlTools.add(btnEdit);
        pnlTools.add(btnDel);

        pnlRight.add(pnlTools,BorderLayout.NORTH);
        pnlRight.add(new JScrollPane(tblMsg),BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,pnlLeft,pnlRight);

        split.setDividerLocation(450);

        add(split,BorderLayout.CENTER);

        btnStart.addActionListener(e->{

            new Thread(this::startServer).start();

            btnStart.setEnabled(false);

            loadData();

        });

        btnAdminSend.addActionListener(e->sendFromAdmin());

        txtAdminInput.addActionListener(e->sendFromAdmin());

        btnSearch.addActionListener(e->loadData());

        btnDel.addActionListener(e->deleteAction());

        btnEdit.addActionListener(e->editAction());

    }

    private void sendFromAdmin(){

        String msg = txtAdminInput.getText().trim();

        if(!msg.isEmpty()){

            String full="[ADMIN]: "+msg;

            txtLog.append(full+"\n");

            broadcast(full);

            saveToDB("ADMIN",msg);

            loadData();

            txtAdminInput.setText("");

        }

    }

    private void broadcast(String msg){

        synchronized(clients){

            for(PrintWriter pw:clients){

                pw.println(msg);

            }

        }

    }

    private void startServer(){

        try{

            ServerSocket ss = new ServerSocket(12345);

            txtLog.append("Server started port 12345\n");

            while(true){

                Socket s = ss.accept();

                new Handler(s).start();

            }

        }catch(Exception e){

            txtLog.append("Port 12345 đang bị chiếm\n");

        }

    }

    class Handler extends Thread{

        Socket s;

        Handler(Socket s){

            this.s=s;

        }

        public void run(){

            try{

                BufferedReader in = new BufferedReader(
                        new InputStreamReader(s.getInputStream()));

                PrintWriter out = new PrintWriter(s.getOutputStream(),true);

                synchronized(clients){

                    clients.add(out);

                }

                String line;

                while((line=in.readLine())!=null){

                    txtLog.append(line+"\n");

                    String[] parts=line.split(": ",2);

                    if(parts.length==2){

                        saveToDB(parts[0],parts[1]);

                    }

                    broadcast(line);

                    loadData();

                }

            }catch(Exception e){}

        }

    }

    private void saveToDB(String sender,String content){

        try(Connection conn = new DBContext().getConnection()){

            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO Messages(Sender,Content) VALUES(?,?)");

            ps.setString(1,sender);
            ps.setString(2,content);

            ps.executeUpdate();

        }catch(Exception e){

            txtLog.append("Lỗi lưu DB\n");

        }

    }

    private void loadData(){

        model.setRowCount(0);

        try(Connection conn = new DBContext().getConnection()){

            PreparedStatement ps = conn.prepareStatement(
                    "SELECT * FROM Messages WHERE Content LIKE ? ORDER BY ID DESC");

            ps.setString(1,"%"+txtSearch.getText()+"%");

            ResultSet rs = ps.executeQuery();

            while(rs.next()){

                model.addRow(new Object[]{
                        rs.getInt("ID"),
                        rs.getString("Sender"),
                        rs.getString("Content")
                });

            }

        }catch(Exception e){}

    }

    private void deleteAction(){

        int row = tblMsg.getSelectedRow();

        if(row==-1) return;

        try(Connection conn = new DBContext().getConnection()){

            PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM Messages WHERE ID=?");

            ps.setInt(1,(int)model.getValueAt(row,0));

            ps.executeUpdate();

            loadData();

        }catch(Exception e){}

    }

    private void editAction(){

        int row = tblMsg.getSelectedRow();

        if(row==-1) return;

        String newMsg = JOptionPane.showInputDialog(this,"Sửa tin nhắn",
                model.getValueAt(row,2));

        if(newMsg!=null){

            try(Connection conn = new DBContext().getConnection()){

                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE Messages SET Content=? WHERE ID=?");

                ps.setString(1,newMsg);

                ps.setInt(2,(int)model.getValueAt(row,0));

                ps.executeUpdate();

                loadData();

            }catch(Exception e){}

        }

    }

    public static void main(String[] args){

        SwingUtilities.invokeLater(()->{

            new ChatServerFrame().setVisible(true);

        });

    }

}