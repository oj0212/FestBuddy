package festbuddy.ui;

import festbuddy.core.FestBuddyEngine;
import festbuddy.exceptions.ApiException;
import festbuddy.model.ChatSession;
import festbuddy.model.Message;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/**
 * Modern dark themed chat UI for FestBuddy.
 *
 * Layout: a left sidebar listing chat sessions (click to reload, plus a
 * New Chat button) and a main area that shows either a welcome screen
 * with sample prompt cards or the active conversation as chat bubbles.
 * User and assistant messages are visually differentiated by colour and
 * alignment. The Groq call runs on a background thread via SwingWorker.
 */
public class FestBuddyGUI extends JFrame {

    private final FestBuddyEngine engine;

    // ---- dark theme palette (charcoal, inspired by the target mockup) ----
    private static final Color BG        = new Color(0x0F, 0x11, 0x14); // near black
    private static final Color SIDEBAR   = new Color(0x16, 0x18, 0x1D);
    private static final Color CARD      = new Color(0x20, 0x23, 0x2A);
    private static final Color CARD_HOV  = new Color(0x2A, 0x2E, 0x36);
    private static final Color USER_BUBBLE = new Color(0x2E, 0x3A, 0x46); // cool grey-blue
    private static final Color BOT_BUBBLE  = new Color(0x1C, 0x1F, 0x25);
    private static final Color ACCENT    = new Color(0xFF, 0x6B, 0x5B); // coral
    private static final Color TEXT      = new Color(0xEC, 0xED, 0xF1);
    private static final Color TEXT_DIM  = new Color(0x9A, 0xA0, 0xAD);
    private static final Color INPUT_BG  = new Color(0x1A, 0x1D, 0x22);

    private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 26);
    private static final Font BODY_FONT  = new Font("SansSerif", Font.PLAIN, 14);
    private static final Font SMALL_FONT = new Font("SansSerif", Font.PLAIN, 12);

    private static final String[] SAMPLE_PROMPTS = {
            "What events are happening on Day 1?",
            "How do I get from the Main Gate to Robowars?",
            "Send me the location link for the Amphitheatre",
            "When does Battle of Bands start?",
            "Remind me about Battle of Bands"
    };

    // ---- components ----
    private JPanel chatPanel;         // holds the message bubbles
    private JScrollPane chatScroll;
    private JPanel sidebarList;       // holds session buttons
    private JTextField inputField;
    private JButton sendButton;

    public FestBuddyGUI(FestBuddyEngine engine) {
        this.engine = engine;
        buildUI();
        refreshSidebar();
        showActiveConversation();
    }

    private void buildUI() {
        setTitle("FestBuddy - Your Festival Assistant");
        setSize(920, 680);
        setMinimumSize(new Dimension(720, 520));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                engine.shutdown();
                dispose();
                System.exit(0);
            }
        });

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);

        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(buildMainArea(), BorderLayout.CENTER);

        setContentPane(root);
    }

    // ---------------- sidebar ----------------

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(SIDEBAR);
        sidebar.setPreferredSize(new Dimension(230, 0));
        sidebar.setBorder(new EmptyBorder(16, 12, 16, 12));

        // header
        JLabel brand = new JLabel("FestBuddy");
        brand.setForeground(ACCENT);
        brand.setFont(new Font("SansSerif", Font.BOLD, 18));
        brand.setBorder(new EmptyBorder(0, 4, 14, 0));
        sidebar.add(brand, BorderLayout.NORTH);

        // scrollable list of sessions
        sidebarList = new JPanel();
        sidebarList.setLayout(new BoxLayout(sidebarList, BoxLayout.Y_AXIS));
        sidebarList.setBackground(SIDEBAR);
        JScrollPane listScroll = new JScrollPane(sidebarList,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        listScroll.setBorder(null);
        listScroll.getViewport().setBackground(SIDEBAR);
        listScroll.getVerticalScrollBar().setUnitIncrement(12);
        sidebar.add(listScroll, BorderLayout.CENTER);

        // new chat button
        JButton newChat = new JButton("+  New Chat");
        styleButton(newChat, CARD, TEXT);
        newChat.setHorizontalAlignment(SwingConstants.LEFT);
        newChat.addActionListener(e -> {
            engine.newSession();
            refreshSidebar();
            showActiveConversation();
        });
        newChat.setBorder(new EmptyBorder(10, 12, 10, 12));
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(SIDEBAR);
        wrap.setBorder(new EmptyBorder(12, 0, 0, 0));
        wrap.add(newChat, BorderLayout.CENTER);
        sidebar.add(wrap, BorderLayout.SOUTH);

        return sidebar;
    }

    private void refreshSidebar() {
        sidebarList.removeAll();
        List<ChatSession> sessions = engine.getSessions();
        String activeId = engine.getActiveSession().getId();
        // newest first
        for (int i = sessions.size() - 1; i >= 0; i--) {
            ChatSession s = sessions.get(i);
            sidebarList.add(sessionButton(s, s.getId().equals(activeId)));
            sidebarList.add(Box.createVerticalStrut(6));
        }
        sidebarList.revalidate();
        sidebarList.repaint();
    }

    private JComponent sessionButton(ChatSession session, boolean active) {
        JButton b = new JButton(session.getTitle());
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setFont(SMALL_FONT);
        b.setForeground(active ? TEXT : TEXT_DIM);
        b.setBackground(active ? CARD_HOV : SIDEBAR);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setBorder(new EmptyBorder(9, 10, 9, 10));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                if (!active) b.setBackground(CARD);
            }
            @Override public void mouseExited(MouseEvent e) {
                if (!active) b.setBackground(SIDEBAR);
            }
        });
        b.addActionListener(e -> {
            engine.switchSession(session.getId());
            refreshSidebar();
            showActiveConversation();
        });
        return b;
    }

    // ---------------- main area ----------------

    private JPanel buildMainArea() {
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(BG);

        chatPanel = new JPanel();
        chatPanel.setLayout(new BoxLayout(chatPanel, BoxLayout.Y_AXIS));
        chatPanel.setBackground(BG);
        chatPanel.setBorder(new EmptyBorder(20, 28, 20, 28));

        chatScroll = new JScrollPane(chatPanel,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        chatScroll.setBorder(null);
        chatScroll.getViewport().setBackground(BG);
        chatScroll.getVerticalScrollBar().setUnitIncrement(16);
        main.add(chatScroll, BorderLayout.CENTER);

        main.add(buildInputBar(), BorderLayout.SOUTH);
        return main;
    }

    private JPanel buildInputBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(BG);
        bar.setBorder(new EmptyBorder(10, 28, 22, 28));

        JPanel field = new JPanel(new BorderLayout(8, 0));
        field.setBackground(INPUT_BG);
        field.setBorder(new RoundedBorder(16, INPUT_BG, 12, 16));

        inputField = new JTextField();
        inputField.setFont(BODY_FONT);
        inputField.setBackground(INPUT_BG);
        inputField.setForeground(TEXT);
        inputField.setCaretColor(TEXT);
        inputField.setBorder(null);
        inputField.putClientProperty("JTextField.placeholderText", "Send a message");
        inputField.addActionListener(e -> onSend());

        sendButton = new JButton("\u27A4"); // arrow
        sendButton.setFont(new Font("SansSerif", Font.BOLD, 16));
        sendButton.setForeground(ACCENT);
        sendButton.setBackground(INPUT_BG);
        sendButton.setFocusPainted(false);
        sendButton.setBorderPainted(false);
        sendButton.setOpaque(false);
        sendButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        sendButton.addActionListener(e -> onSend());

        field.add(inputField, BorderLayout.CENTER);
        field.add(sendButton, BorderLayout.EAST);
        bar.add(field, BorderLayout.CENTER);
        return bar;
    }

    // ---------------- welcome screen ----------------

    private void showWelcome() {
        chatPanel.removeAll();

        chatPanel.add(Box.createVerticalStrut(30));
        JLabel title = new JLabel("FestBuddy");
        title.setFont(TITLE_FONT);
        title.setForeground(TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        chatPanel.add(title);

        JLabel sub = new JLabel("Ask me anything about the festival");
        sub.setFont(BODY_FONT);
        sub.setForeground(TEXT_DIM);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        sub.setBorder(new EmptyBorder(8, 0, 26, 0));
        chatPanel.add(sub);

        for (String prompt : SAMPLE_PROMPTS) {
            chatPanel.add(sampleCard(prompt));
            chatPanel.add(Box.createVerticalStrut(12));
        }

        chatPanel.revalidate();
        chatPanel.repaint();
    }

    private JComponent sampleCard(String prompt) {
        JButton card = new JButton(prompt);
        card.setFont(BODY_FONT);
        card.setForeground(TEXT);
        card.setBackground(CARD);
        card.setFocusPainted(false);
        card.setBorderPainted(false);
        card.setOpaque(true);
        card.setHorizontalAlignment(SwingConstants.CENTER);
        card.setBorder(new RoundedBorder(14, CARD, 16, 18));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.setMaximumSize(new Dimension(560, 60));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                card.setBackground(CARD_HOV);
                card.setBorder(new RoundedBorder(14, CARD_HOV, 16, 18));
            }
            @Override public void mouseExited(MouseEvent e) {
                card.setBackground(CARD);
                card.setBorder(new RoundedBorder(14, CARD, 16, 18));
            }
        });
        card.addActionListener(e -> {
            inputField.setText(prompt);
            onSend();
        });
        return card;
    }

    // ---------------- conversation rendering ----------------

    private void showActiveConversation() {
        List<Message> history = engine.getActiveSession().getMemory().getHistory();
        if (history.isEmpty()) {
            showWelcome();
            return;
        }
        chatPanel.removeAll();
        for (Message m : history) {
            chatPanel.add(bubble(m.getText(), m.getRole() == Message.Role.USER));
            chatPanel.add(Box.createVerticalStrut(12));
        }
        chatPanel.revalidate();
        chatPanel.repaint();
        scrollToBottom();
    }

    /** One chat bubble. User bubbles are right aligned and lighter; bot left and darker. */
    private JComponent bubble(String text, boolean isUser) {
        JPanel row = new JPanel(new FlowLayout(isUser ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        row.setBackground(BG);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JPanel bubble = new JPanel(new BorderLayout());
        bubble.setBackground(isUser ? USER_BUBBLE : BOT_BUBBLE);
        bubble.setBorder(new RoundedBorder(16, isUser ? USER_BUBBLE : BOT_BUBBLE, 12, 16));

        JLabel who = new JLabel(isUser ? "You" : "FestBuddy");
        who.setFont(new Font("SansSerif", Font.BOLD, 11));
        who.setForeground(isUser ? new Color(0xBFD3E6) : ACCENT);
        who.setBorder(new EmptyBorder(0, 2, 4, 0));

        JTextArea body = new JTextArea(text);
        body.setEditable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setFont(BODY_FONT);
        body.setForeground(TEXT);
        body.setBackground(isUser ? USER_BUBBLE : BOT_BUBBLE);
        body.setBorder(null);

        int maxWidth = 460;
        body.setSize(new Dimension(maxWidth, Short.MAX_VALUE));
        int prefH = body.getPreferredSize().height;
        int prefW = Math.min(maxWidth, Math.max(80, body.getPreferredSize().width));
        body.setPreferredSize(new Dimension(prefW, prefH));

        JPanel inner = new JPanel();
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setBackground(isUser ? USER_BUBBLE : BOT_BUBBLE);
        who.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(who);
        inner.add(body);
        bubble.add(inner, BorderLayout.CENTER);

        row.add(bubble);
        return row;
    }

    // ---------------- send flow ----------------

    private void onSend() {
        final String query = inputField.getText().trim();
        if (query.isEmpty()) {
            return;
        }
        inputField.setText("");
        setBusy(true);

        // render the user bubble immediately
        if (engine.getActiveSession().getMemory().getHistory().isEmpty()) {
            chatPanel.removeAll(); // clear the welcome screen
        }
        chatPanel.add(bubble(query, true));
        chatPanel.add(Box.createVerticalStrut(12));
        JComponent thinking = bubble("...", false);
        chatPanel.add(thinking);
        chatPanel.add(Box.createVerticalStrut(12));
        chatPanel.revalidate();
        chatPanel.repaint();
        scrollToBottom();

        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                try {
                    return engine.ask(query);
                } catch (ApiException ex) {
                    return "Sorry, I could not reach the assistant. " + ex.getMessage();
                } catch (Exception ex) {
                    return "Something went wrong: " + ex.getMessage();
                }
            }
            @Override protected void done() {
                // rebuild the whole conversation cleanly (drops the "..." placeholder)
                showActiveConversation();
                refreshSidebar();       // title may have changed
                setBusy(false);
                inputField.requestFocusInWindow();
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        inputField.setEnabled(!busy);
        sendButton.setEnabled(!busy);
    }

    private void scrollToBottom() {
        SwingUtilities.invokeLater(() -> {
            JScrollBar v = chatScroll.getVerticalScrollBar();
            v.setValue(v.getMaximum());
        });
    }

    // ---------------- helpers ----------------

    private void styleButton(JButton b, Color bg, Color fg) {
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(BODY_FONT);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** A rounded rectangle border that also paints its fill colour. */
    private static class RoundedBorder extends AbstractBorder {
        private final int radius;
        private final Color fill;
        private final int padV, padH;

        RoundedBorder(int radius, Color fill, int padV, int padH) {
            this.radius = radius;
            this.fill = fill;
            this.padV = padV;
            this.padH = padH;
        }

        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(x, y, w - 1, h - 1, radius, radius);
            g2.dispose();
        }

        @Override public Insets getBorderInsets(Component c) {
            return new Insets(padV, padH, padV, padH);
        }

        @Override public Insets getBorderInsets(Component c, Insets insets) {
            insets.left = insets.right = padH;
            insets.top = insets.bottom = padV;
            return insets;
        }
    }
}
