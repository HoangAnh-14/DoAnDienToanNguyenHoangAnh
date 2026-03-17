package dadt;

import java.io.*;
import java.net.*;
import java.awt.*;
import javax.swing.*;

public class ChatClientFrame extends JFrame {
    private JTextArea txtChat = new JTextArea();
    private JTextField txtIn = new JTextField();
    private JButton btnSend = new JButton("GỬI");
    private String user;
    private PrintWriter out;

    public ChatClientFrame() {
        user = JOptionPane.showInputDialog(this, "Nhập biệt danh:");
        if (user == null || user.isEmpty()) user = "Guest";

        setTitle("Messenger - " + user);
        setSize(400, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(5,5));

        txtChat.setEditable(false);
        txtChat.setBackground(new Color(245, 245, 245));
        add(new JScrollPane(txtChat), BorderLayout.CENTER);

        JPanel pnl = new JPanel(new BorderLayout(5,5));
        pnl.add(txtIn, BorderLayout.CENTER);
        pnl.add(btnSend, BorderLayout.EAST);
        add(pnl, BorderLayout.SOUTH);

        connect();
        btnSend.addActionListener(e -> send());
        txtIn.addActionListener(e -> send());
    }

    private void connect() {
        try {
            // "127.0.0.1" hoặc "localhost"
            Socket s = new Socket("127.0.0.1", 12345);
            out = new PrintWriter(s.getOutputStream(), true);
            new Thread(() -> {
                try {
                    BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                    String line;
                    while ((line = in.readLine()) != null) {
                        txtChat.append(line + "\n");
                    }
                } catch (Exception e) {}
            }).start();
        } catch (Exception e) {
            txtChat.append("[LỖI] KHÔNG KẾT NỐI ĐƯỢC SERVER!\n");
            txtChat.append("Mẹo: Hãy chạy ChatServerFrame trước và nhấn nút 'KÍCH HOẠT'.\n");
        }
    }

    private void send() {
        if (!txtIn.getText().trim().isEmpty()) {
            out.println(user + ": " + txtIn.getText());
            txtIn.setText("");
        }
    }

    public static void main(String[] args) {
        new ChatClientFrame().setVisible(true);
    }
}