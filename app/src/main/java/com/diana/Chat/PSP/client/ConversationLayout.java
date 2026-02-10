package com.diana.Chat.PSP.client;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Base64;

/**
 * Clase encargada del diseño gráfico del panel de chat.
 * Inserta burbujas de texto, imágenes, archivos y mensajes del sistema
 * en un `JTextPane` con formato tipo WhatsApp.
 * @author Diana Duta
 */
public class ConversationLayout extends JPanel {
    //-----------------------------------------------
    // CAMPOS
    //-----------------------------------------------

    private final JTextPane tpChat = new JTextPane();     // Área de chat
    private final StyledDocument doc;                     // Documento con formato
    private final LoginData data;                         // Datos del usuario actual
    
    //-----------------------------------------------
    // CONSTRUCTOR
    //-----------------------------------------------
    
    /**
     * Constructor que configura el panel de conversación visual.
     * @param data Datos del usuario actual (para el avatar, etc.)
     */
    public ConversationLayout(LoginData data) {
        super(new BorderLayout());
        this.data = data;
        tpChat.setEditable(false);
        doc = tpChat.getStyledDocument();
        add(new JScrollPane(tpChat), BorderLayout.CENTER);
    }
    //-----------------------------------------------
    // MÉTODOS PÚBLICOS
    //-----------------------------------------------
    
    /**
     * Devuelve el documento de estilo usado para insertar texto.
     * @return StyledDocument interno del JTextPane.
     */
    public StyledDocument getDocument() {
        return doc;
    }

    /**
     * Mueve el cursor del JTextPane al final del documento.
     */
    public void insertCaret() {
        tpChat.setCaretPosition(doc.getLength());
    }

    /**
     * Inserta un mensaje de texto en forma de burbuja alineada.
     * @param user Nombre del remitente
     * @param text Texto del mensaje
     * @param avatar Avatar del usuario
     * @param isOwn Indica si es un mensaje del usuario actual
     * @throws BadLocationException si ocurre un error al insertar
     */
    public void insertMessage(String user, String text, ImageIcon avatar, boolean isOwn) throws BadLocationException {
        JPanel bubble = createBubble(isOwn);
        JLabel lbl = new JLabel(isOwn ? text : "<html><b>" + user + ":</b> " + text + "</html>");
        lbl.setHorizontalAlignment(isOwn ? SwingConstants.RIGHT : SwingConstants.LEFT);
        lbl.setOpaque(false);
        bubble.add(lbl, BorderLayout.CENTER);
        bubble.add(new JLabel(avatar), isOwn ? BorderLayout.EAST : BorderLayout.WEST);
        commitComponent(bubble);
    }

    /**
     * Inserta una imagen dentro del chat con opción de ampliarla o guardarla.
     * @param user Usuario remitente
     * @param img Imagen a mostrar
     * @param name Nombre del archivo
     * @param bytes Datos binarios
     * @param avatar Avatar del remitente
     * @param isOwn Si el mensaje es propio o no
     * @throws BadLocationException si hay error al insertar
     */
    public void insertImageMessage(String user, BufferedImage img, String name, byte[] bytes, ImageIcon avatar, boolean isOwn) throws BadLocationException {
        int max = 100;
        int w = img.getWidth(), h = img.getHeight();
        double ratio = Math.min((double) max / w, (double) max / h);

        ImageIcon thumb = new ImageIcon(img.getScaledInstance((int) (w * ratio), (int) (h * ratio), Image.SCALE_SMOOTH));
        JLabel pic = new JLabel(thumb);
        pic.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // Abrir imagen en ventana nueva al hacer clic
        pic.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                JFrame fr = new JFrame(name);
                fr.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                fr.add(new JScrollPane(new JLabel(new ImageIcon(img))), BorderLayout.CENTER);
                Dimension sc = Toolkit.getDefaultToolkit().getScreenSize();
                fr.setSize(sc.width - 50, sc.height - 50);
                fr.setLocationRelativeTo(null);
                fr.setVisible(true);
            }
        });

        // Botón para guardar imagen
        JButton btn = new JButton("Guardar");
        btn.setOpaque(false);
        btn.addActionListener(e -> saveFile(name, bytes));

        // Panel interior con miniatura y botón
        JPanel content = new JPanel(new FlowLayout(isOwn ? FlowLayout.RIGHT : FlowLayout.LEFT, 5, 0));
        content.setOpaque(false);
        content.add(pic);
        if (!isOwn) content.add(btn);

        // Burbuja final con avatar
        JPanel bubble = createBubble(isOwn);
        if (isOwn) bubble.add(new JLabel(avatar), BorderLayout.EAST);
        bubble.add(content, BorderLayout.CENTER);
        if (!isOwn) bubble.add(new JLabel(avatar), BorderLayout.WEST);

        commitComponent(bubble);
    }

    /**
     * Inserta un archivo recibido con nombre y botón para guardarlo.
     * @param user Usuario remitente
     * @param filename Nombre del archivo
     * @param bytes Contenido del archivo
     * @param avatar Avatar del remitente
     * @param isOwn Indica si el archivo lo envió el usuario actual
     * @throws BadLocationException si hay error al insertar
     */
    public void insertFileMessage(String user, String filename, byte[] bytes, ImageIcon avatar, boolean isOwn) throws BadLocationException {
        JLabel fileIcon = new JLabel(filename, UIManager.getIcon("FileView.fileIcon"), JLabel.LEFT);
        fileIcon.setOpaque(false);

        JButton btn = new JButton("Guardar");
        btn.setOpaque(false);
        btn.addActionListener(e -> saveFile(filename, bytes));

        JPanel content = new JPanel(new FlowLayout(isOwn ? FlowLayout.RIGHT : FlowLayout.LEFT, 5, 0));
        content.setOpaque(false);
        content.add(fileIcon);
        if (!isOwn) content.add(btn);

        JPanel bubble = createBubble(isOwn);
        if (isOwn) bubble.add(new JLabel(avatar), BorderLayout.EAST);
        bubble.add(content, BorderLayout.CENTER);
        if (!isOwn) bubble.add(new JLabel(avatar), BorderLayout.WEST);

        commitComponent(bubble);
    }

    /**
     * Inserta un mensaje del sistema (centrado sin avatar).
     * @param msg Texto del mensaje de sistema
     * @throws BadLocationException si falla al escribir en el documento
     */
    public void insertSystemMessage(String msg) throws BadLocationException {
        doc.insertString(doc.getLength(), "[ " + msg + " ]\n", null);
        insertCaret();
    }

    //-----------------------------------------------
    // MÉTODOS PRIVADOS
    //-----------------------------------------------

    /**
     * Crea un contenedor tipo burbuja con color personalizado según remitente.
     * @param isOwn Si es un mensaje del usuario actual
     * @return Panel con estilo de burbuja
     */
    private JPanel createBubble(boolean isOwn) {
        JPanel bubble = new JPanel(new BorderLayout(5, 0));
        bubble.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        bubble.setBackground(isOwn ? new Color(240, 240, 240) : new Color(220, 248, 198));
        bubble.setOpaque(true);
        return bubble;
    }

    /**
     * Inserta un componente Swing como parte del JTextPane.
     * @param comp Componente visual (mensaje, imagen, archivo…)
     * @throws BadLocationException si falla la inserción
     */
    private void commitComponent(JComponent comp) throws BadLocationException {
        tpChat.insertComponent(comp);
        doc.insertString(doc.getLength(), "\n", null);
        insertCaret();
    }

    /**
     * Abre un cuadro de diálogo para guardar un archivo.
     * @param name Nombre sugerido del archivo
     * @param data Datos binarios a guardar
     */
    private void saveFile(String name, byte[] data) {
        FileDialog fd = new FileDialog((Frame) SwingUtilities.getWindowAncestor(this), "Guardar archivo", FileDialog.SAVE);
        fd.setFile(name);
        fd.setVisible(true);
        String dir = fd.getDirectory();
        String file = fd.getFile();
        
        if (dir != null && file != null) {
            try (FileOutputStream fos = new FileOutputStream(new File(dir, file))) {
                fos.write(data);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error guardando: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
