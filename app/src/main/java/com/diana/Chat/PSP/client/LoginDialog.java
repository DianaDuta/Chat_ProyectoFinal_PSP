package com.diana.Chat.PSP.client;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Diálogo modal de login para la aplicación de chat.
 * Permite seleccionar usuario, avatar, IP y puerto.
 * Guarda historial en fichero de caché y permite su reutilización. 
 * @author Diana Duta
 */
public class LoginDialog extends JDialog {

    // Tamaño fijo para la vista previa del avatar
    private static final int AVATAR_SIZE = 60;
    
    //-----------------------------------------------
    // COMPONENTES DE UI
    //-----------------------------------------------

    // Componentes del formulario
    private final JComboBox<String> cbHistory = new JComboBox<>();
    private final JTextField tfNick    = new JTextField(15);
    private final JButton    btnAvatar = new JButton("Seleccionar...");
    private final JLabel     lblPreview = new JLabel();
    private final JTextField tfIp      = new JTextField("127.0.0.1", 15);
    private final JTextField tfPort    = new JTextField("12345", 6);

    private final JButton btnConnect = new JButton("Conectar");
    private final JButton btnCancel  = new JButton("Cancelar");

    private ImageIcon chosenAvatar;
    private LoginData result;

    //-----------------------------------------------
    // CONSTRUCTOR
    //-----------------------------------------------
    
    /**
     * Constructor privado. Se encarga de configurar y mostrar el formulario de login.
     * @param owner Ventana padre sobre la que se centra el diálogo.
     */
    private LoginDialog(Frame owner) {
        super(owner, "Login ChatApp", true); // diálogo modal
        loadCache();    // Carga historial desde el archivo de caché
        initUI();       // Crea la interfaz gráfica
        pack();         // Ajusta tamaño al contenido
        setResizable(false);             // No redimensionable
        setLocationRelativeTo(owner);    // Centrado
    }

    //-----------------------------------------------
    // MÉTODOS
    //-----------------------------------------------
    /**
     * Carga el historial guardado de conexiones anteriores y lo muestra en el combo.
     * Al seleccionar un registro se rellenan automáticamente los campos de nick, IP y puerto.
     */
    private void loadCache() {
        List<String[]> entries = CacheManager.load(); // Carga lista de registros
        cbHistory.addItem("Nuevo usuario"); // Primera opción del combo
        for (String[] e : entries) {
            cbHistory.addItem(e[0] + "|" + e[1] + "|" + e[2]);
        }

        // Acción al cambiar la selección del combo
        cbHistory.addActionListener(ev -> {
            String sel = (String) cbHistory.getSelectedItem();
            if (sel != null && !sel.equals("Nuevo usuario")) {
                String[] p = sel.split("\\|");
                tfNick.setText(p[0]);
                tfIp.setText(p[1]);
                tfPort.setText(p[2]);
            } else {
                tfNick.setText(""); // nuevo usuario → limpiar campo
            }
        });
    }

    /**
     * Inicializa la interfaz gráfica del diálogo.
     * Incluye el formulario con GridBagLayout y los botones de acción.
     */
    private void initUI() {
        // Configuración del avatar
        lblPreview.setPreferredSize(new Dimension(AVATAR_SIZE, AVATAR_SIZE));
        lblPreview.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        lblPreview.setOpaque(true);
        lblPreview.setBackground(Color.WHITE);
        btnAvatar.addActionListener(e -> chooseAvatar());

        // Activar botón de conexión solo si hay nick
        btnConnect.setEnabled(false);
        tfNick.getDocument().addDocumentListener(new SimpleDocumentListener() {
            @Override public void update() {
                btnConnect.setEnabled(!tfNick.getText().trim().isEmpty());
            }
        });

        // Construcción del formulario
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 20, 4, 20);
        c.anchor = GridBagConstraints.WEST;

        // Historial
        c.gridx = 0; c.gridy = 0; c.gridwidth = 3; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(cbHistory, c);

        // Nick
        c.gridy = 1; c.gridx = 0; c.gridwidth = 1; c.fill = GridBagConstraints.NONE;
        form.add(new JLabel("Nick:"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        form.add(tfNick, c);

        // Avatar preview
        c.gridx = 2; c.gridheight = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        form.add(lblPreview, c);
        c.gridheight = 1;

        // Botón avatar
        c.gridy = 2; c.gridx = 0;
        form.add(new JLabel("Avatar:"), c);
        c.gridx = 1;
        form.add(btnAvatar, c);

        // IP destino
        c.gridy = 3; c.gridx = 0;
        form.add(new JLabel("IP destino:"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(tfIp, c);

        // Puerto destino
        c.gridy = 4; c.gridx = 0; c.fill = GridBagConstraints.NONE;
        form.add(new JLabel("Puerto destino:"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(tfPort, c);

        // Botones inferiores
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 20));
        buttons.add(btnConnect);
        buttons.add(btnCancel);
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 9));

        btnConnect.addActionListener(e -> onConnect());
        btnCancel.addActionListener(e -> onCancel());

        // Tecla ESC también cancela
        getRootPane().registerKeyboardAction(e -> onCancel(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);

        // Añadir todo al contenido principal
        setLayout(new BorderLayout(10,10));
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    /**
     * Abre un diálogo para elegir un archivo de imagen como avatar.
     * Redimensiona la imagen y la muestra como vista previa.
     */
    private void chooseAvatar() {
        FileDialog fd = new FileDialog(this, "Selecciona avatar", FileDialog.LOAD);
        fd.setFilenameFilter((dir, name) -> {
            String lower = name.toLowerCase();
            return lower.endsWith(".png") || lower.endsWith(".jpg") || 
                   lower.endsWith(".jpeg") || lower.endsWith(".gif");
        });
        fd.setVisible(true);

        String dir = fd.getDirectory(), file = fd.getFile();
        if (dir != null && file != null) {
            try {
                BufferedImage img = ImageIO.read(new File(dir, file));
                Image scaled = img.getScaledInstance(AVATAR_SIZE, AVATAR_SIZE, Image.SCALE_SMOOTH);
                chosenAvatar = new ImageIcon(scaled);
                lblPreview.setIcon(chosenAvatar);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                    "Error al cargar avatar: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Valida los datos introducidos, guarda en caché y crea el objeto LoginData.
     * Cierra el diálogo si todo es válido.
     */
    private void onConnect() {
        String nick = tfNick.getText().trim();
        String ip   = tfIp.getText().trim();
        int port;

        try {
            port = Integer.parseInt(tfPort.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                "Puerto inválido.",
                "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Si no hay avatar, se usa uno vacío
        if (chosenAvatar == null) {
            BufferedImage empty = new BufferedImage(AVATAR_SIZE, AVATAR_SIZE, BufferedImage.TYPE_INT_ARGB);
            chosenAvatar = new ImageIcon(empty);
        }

        // Guardamos esta conexión en el historial
        CacheManager.addAndSave(nick, ip, port);

        // Creamos el objeto con los datos recogidos
        result = new LoginData(nick, chosenAvatar, ip, port);
        dispose(); // Cierra el diálogo
    }

    /**
     * Cancela el login (no se guardan datos).
     */
    private void onCancel() {
        result = null;
        dispose();
    }

    /**
     * Muestra el diálogo de login y devuelve el objeto LoginData si se ha completado con éxito.
     * @param owner Ventana padre (puede ser null)
     * @return Objeto LoginData con nick, IP, puerto y avatar, o null si se cancela.
     */
    public static LoginData showDialog(Frame owner) {
        LoginDialog dlg = new LoginDialog(owner);
        dlg.setVisible(true);
        return dlg.result;
    }

    /**
     * Interfaz simplificada para escuchar cambios en JTextField y similares.
     * Implementa los tres métodos de DocumentListener y redirige a `update()`.
     */
    private abstract static class SimpleDocumentListener implements javax.swing.event.DocumentListener {
        public abstract void update();
        @Override
        public void insertUpdate(javax.swing.event.DocumentEvent e) { update(); }
        @Override
        public void removeUpdate(javax.swing.event.DocumentEvent e) { update(); }
        @Override
        public void changedUpdate(javax.swing.event.DocumentEvent e) { update(); }
    }
}