package com.diana.Chat.PSP.client;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Ventana principal del cliente Swing.
 * Gestiona múltiples conversaciones en pestañas (una por usuario).
 * Cada pestaña se puede cerrar con una "X", y permite enviar texto o archivos.
 */
public class ChatWindow extends JFrame {

    //-----------------------------------------------
    // COMPONENTES DE UI
    //-----------------------------------------------
    private final JTabbedPane tabs    = new JTabbedPane();     // Pestañas de conversación
    private final JButton btnNew      = new JButton("Nuevo chat");
    private final JButton btnFile     = new JButton("Enviar archivo");
    private final JTextField tfInput  = new JTextField(30);    // Campo de entrada de texto
    private final JButton btnSend     = new JButton("Enviar");

    //-----------------------------------------------
    // CONSTRUCTOR
    //-----------------------------------------------

    public ChatWindow() {
        super("Chat Multisesion");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(5,5));
        ((JComponent)getContentPane()).setBorder(
            BorderFactory.createEmptyBorder(10,10,10,10)
        );

        // Panel superior (NORTH): botón "Nuevo chat"
        JPanel north = new JPanel(new FlowLayout(FlowLayout.LEFT));
        north.add(btnNew);
        add(north, BorderLayout.NORTH);

        // Panel central (CENTER): pestañas
        add(tabs, BorderLayout.CENTER);

        // Panel inferior (SOUTH): enviar archivo, campo texto y botón enviar
        JPanel south = new JPanel(new BorderLayout(5,5));

        JPanel west = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        west.add(btnFile);
        south.add(west, BorderLayout.WEST);

        south.add(tfInput, BorderLayout.CENTER);
        south.add(btnSend, BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);

        // Tamaño de ventana y centrado
        setSize(650, 400);
        setLocationRelativeTo(null);

        // Acciones de botones
        btnNew.addActionListener(e -> openTab());
        btnFile.addActionListener(e -> sendFileCurrent());
        btnSend.addActionListener(e -> sendTextCurrent());
        tfInput.addActionListener(e -> sendTextCurrent());
    }

    //-----------------------------------------------
    // MÉTODOS DE GESTIÓN DE PESTAÑAS
    //-----------------------------------------------

    /**
     * Añade una nueva pestaña con el nombre del usuario
     * y un botón "X" para cerrarla.
     * @param data LoginData del usuario con el que se chatea
     */
    public void addChat(LoginData data) {
        ConversationPanel conv = new ConversationPanel(data); // Panel de conversación
        tabs.addTab(data.getUsername(), conv); // Añade la pestaña
        int index = tabs.indexOfComponent(conv); // Posición de la pestaña

        // Header personalizado con nombre y botón "X"
        JPanel tabHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabHeader.setOpaque(false);

        JLabel lblTitle = new JLabel(" " + data.getUsername() + " ");
        tabHeader.add(lblTitle);

        JButton btnClose = new JButton(" X");
        btnClose.setFont(btnClose.getFont().deriveFont(Font.PLAIN, 10f));
        btnClose.setMargin(new Insets(0, 4, 0, 4));
        btnClose.setBorder(null);
        btnClose.setFocusable(false);
        btnClose.setContentAreaFilled(false);
        btnClose.addActionListener(e -> {
            conv.disconnect();      // Notifica cierre al servidor
            tabs.remove(conv);      // Quita la pestaña de la UI
        });

        tabHeader.add(btnClose);

        // Asocia el header personalizado a la pestaña
        tabs.setTabComponentAt(index, tabHeader);

        // Selecciona esta pestaña como activa
        tabs.setSelectedComponent(conv);
    }

    //-----------------------------------------------
    // MÉTODOS PRIVADOS
    //-----------------------------------------------

    /**
     * Abre un nuevo diálogo de login y añade una pestaña si se confirma.
     */
    private void openTab() {
        LoginData data = LoginDialog.showDialog(this);
        if (data != null) {
            addChat(data);
        }
    }

    /**
     * Devuelve el panel de conversación activo actualmente.
     * @return ConversationPanel activo o null si no hay
     */
    private ConversationPanel getCurrent() {
        Component c = tabs.getSelectedComponent();
        return (c instanceof ConversationPanel) ? (ConversationPanel) c : null;
    }

    /**
     * Envía el texto del campo de entrada a la pestaña actual.
     */
    private void sendTextCurrent() {
        ConversationPanel conv = getCurrent();
        if (conv != null) {
            String text = tfInput.getText().trim();
            if (!text.isEmpty()) conv.sendText(text); // Enviar si hay texto
            tfInput.setText(""); // Limpiar campo
        }
    }

    /**
     * Abre el diálogo de archivos y envía el archivo al chat actual.
     */
    private void sendFileCurrent() {
        ConversationPanel conv = getCurrent();
        if (conv != null) conv.sendFile();
    }

    //-----------------------------------------------
    // MAIN: Punto de entrada
    //-----------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            // 1) Pedimos login inicial
            LoginData data = LoginDialog.showDialog(null);
            if (data == null) {
                System.exit(0); // Si se cancela, se sale
            }

            // 2) Creamos la ventana y cargamos la primera pestaña
            ChatWindow w = new ChatWindow();
            w.addChat(data);
            w.setVisible(true);
        });
    }
}
