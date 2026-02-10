package com.diana.Chat.PSP.client;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.text.BadLocationException;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.Base64;

/**
 * Panel de conversación individual dentro del chat.
 * Se encarga de mostrar mensajes, gestionar archivos, imágenes y reconexiones.
 */
public class ConversationPanel extends JPanel {

    //-----------------------------------------------
    // CAMPOS
    //-----------------------------------------------
    // Layout visual que contiene los mensajes enviados/recibidos
    private final ConversationLayout layout;

    // Cliente que se encarga de la conexión y envío de mensajes al servidor
    private final ClientChat client = new ClientChat();

    // Conjunto de archivos enviados por el usuario actual (para evitar mostrarlos duplicados)
    private final Set<String> sentFiles = new HashSet<>();

    // Datos de la conexión y del usuario con el que se conversa
    private LoginData data;

    // Mapa de avatares recibidos, indexados por nombre de usuario
    private final Map<String, ImageIcon> avatars = new HashMap<>();

    //-----------------------------------------------
    // CONSTRUCTOR
    //-----------------------------------------------
    
    /**
     * Constructor del panel de conversación.
     * Inicializa el layout visual y establece la conexión con el usuario remoto.
     *
     * @param data Datos del contacto remoto (usuario, ip, puerto, avatar)
     */
    public ConversationPanel(LoginData data) {
        super(new BorderLayout(5, 5)); // Establece el layout principal del panel
        this.data = data; // Guarda los datos del contacto
        layout = new ConversationLayout(data); // Crea el layout con esos datos
        add(layout, BorderLayout.CENTER); // Añade el layout al centro del panel
        connect(); // Intenta conectarse al servidor remoto
    }

    //-----------------------------------------------
    // MÉTODOS
    //-----------------------------------------------
    /**
     * Inicia la conexión con el servidor remoto.
     * Si no se puede conectar, da opción a seleccionar una entrada desde la caché o hacer login manual.
     */
    private void connect() {
        Consumer<String> onReceive = this::handleMessage; // Define qué hacer al recibir un mensaje

        // Conexión en un hilo aparte para no bloquear la interfaz
        new Thread(() -> {
            try {
                client.connect(data, onReceive); // Intenta conectar usando los datos de login
            } catch (IOException ex) {
                // Si no se puede conectar, muestra un diálogo de error en la interfaz
                SwingUtilities.invokeLater(() -> {
                    int choice = JOptionPane.showOptionDialog(
                        this,
                        "No se pudo conectar a " + data.getServerIp() + ":" + data.getServerPort() +
                                "\n¿Quieres verificar los datos de conexión?",
                        "Error de conexión",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.ERROR_MESSAGE,
                        null,
                        new String[]{"Verificar", "Cancelar"},
                        "Verificar"
                    );

                    if (choice == JOptionPane.YES_OPTION) {
                        // Si el usuario quiere verificar, se carga la caché
                        List<String[]> cache = CacheManager.load();
                        String[] options = cache.stream()
                                .map(arr -> arr[0] + " @ " + arr[1] + ":" + arr[2])
                                .toArray(String[]::new);

                        String selection = null;
                        if (options.length > 0) {
                            // Muestra opciones guardadas de conexiones anteriores
                            selection = (String) JOptionPane.showInputDialog(
                                this,
                                "Selecciona una entrada guardada o presiona Cancelar para reingresar manualmente:",
                                "Cache de conexiones",
                                JOptionPane.QUESTION_MESSAGE,
                                null,
                                options,
                                options[0]
                            );
                        }

                        if (selection != null) {
                            // Si se elige una entrada guardada, la actualiza
                            String[] parts = selection.split(" @ ")[1].split(":");
                            data = new LoginData(
                                data.getUsername(),
                                data.getAvatar(),
                                parts[0],
                                Integer.parseInt(parts[1])
                            );
                            CacheManager.addAndSave(data.getUsername(), data.getServerIp(), data.getServerPort());
                            connect(); // Reintenta conexión
                        } else {
                            // Si no se elige nada, muestra el diálogo de login manual
                            LoginData nuevo = LoginDialog.showDialog(
                                (Frame) SwingUtilities.getWindowAncestor(this)
                            );
                            if (nuevo != null) {
                                data = nuevo;
                                CacheManager.addAndSave(data.getUsername(), data.getServerIp(), data.getServerPort());
                                connect();
                            }
                        }
                    }
                });
            }
        }, "Connector").start(); // Nombra el hilo como "Connector"
    }

    /**
     * Envía un mensaje de texto al servidor.
     * @param text El contenido del mensaje
     */
    public void sendText(String text) {
        sendAvatar(); // Envía el avatar por si no ha sido recibido todavía
        client.sendMessage(text); // Envía el mensaje al servidor
    }

    /**
     * Muestra un diálogo para seleccionar un archivo del sistema y enviarlo codificado en base64.
     */
    public void sendFile() {
        FileDialog fd = new FileDialog(
            (Frame) SwingUtilities.getWindowAncestor(this),
            "Seleccionar archivo", FileDialog.LOAD
        );
        fd.setVisible(true);
        String dir = fd.getDirectory();
        String file = fd.getFile();
        if (dir == null || file == null) return;

        try {
            sendAvatar(); // Envía avatar antes del archivo
            byte[] bytes = Files.readAllBytes(new File(dir, file).toPath());
            String b64 = Base64.getEncoder().encodeToString(bytes); // Codifica el archivo
            String msg = String.format("FILE:%s:%s:%s", data.getUsername(), file, b64);
            sentFiles.add(msg); // Guarda este archivo como enviado
            client.sendMessage(msg); // Lo envía al servidor
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                this,
                "Error leyendo archivo: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Envía el avatar del usuario al servidor en formato base64.
     */
    private void sendAvatar() {
        try {
            Image img = data.getAvatar().getImage();
            BufferedImage bimg = new BufferedImage(
                img.getWidth(null), img.getHeight(null),
                BufferedImage.TYPE_INT_ARGB
            );
            Graphics2D g = bimg.createGraphics();
            g.drawImage(img, 0, 0, null); // Copia la imagen
            g.dispose();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(bimg, "png", baos); // Guarda en memoria como PNG
            String b64 = Base64.getEncoder().encodeToString(baos.toByteArray());
            client.sendMessage("AVATAR:" + data.getUsername() + ":" + b64); // Envía mensaje de tipo AVATAR
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Procesa los mensajes que llegan desde el servidor: texto, archivo o avatar.
     * @param msg El mensaje recibido
     */
    private void handleMessage(String msg) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Detecta si es un archivo (por prefijo FILE:)
                if (msg.startsWith("FILE:")) {
                    String[] parts = msg.split(":", 4);
                    if (parts.length != 4) return;

                    String sender = parts[1];
                    String name = parts[2];
                    byte[] dataBytes = Base64.getDecoder().decode(parts[3]);
                    boolean isOwn = sender.equals(data.getUsername());
                    ImageIcon avatar = avatars.getOrDefault(sender, data.getAvatar());

                    // Si es un archivo reenviado por el servidor que yo mismo envié, evita duplicarlo
                    if (isOwn && sentFiles.remove(msg)) {
                        BufferedImage img = null;
                        try {
                            img = ImageIO.read(new ByteArrayInputStream(dataBytes));
                        } catch (IOException ignored) {}
                        if (img != null) {
                            layout.insertImageMessage(sender, img, name, dataBytes, avatar, true);
                        } else {
                            layout.insertFileMessage(sender, name, dataBytes, avatar, true);
                        }
                        return;
                    }

                    // Si lo envió otra persona
                    BufferedImage img = null;
                    try {
                        img = ImageIO.read(new ByteArrayInputStream(dataBytes));
                    } catch (IOException ignored) {}
                    if (img != null) {
                        layout.insertImageMessage(sender, img, name, dataBytes, avatar, false);
                    } else {
                        layout.insertFileMessage(sender, name, dataBytes, avatar, false);
                    }
                    return;
                }

                // Si el mensaje es de tipo AVATAR: actualiza el avatar de otro usuario
                if (msg.startsWith("AVATAR:")) {
                    String[] p = msg.split(":", 3);
                    String user = p[1];
                    byte[] imgData = Base64.getDecoder().decode(p[2]);
                    try {
                        BufferedImage img = ImageIO.read(new ByteArrayInputStream(imgData));
                        avatars.put(user, new ImageIcon(
                            img.getScaledInstance(40, 40, Image.SCALE_SMOOTH)
                        ));
                    } catch (IOException ignored) {}
                }

                // CHUNK es para archivos grandes divididos (sin implementar)
                else if (msg.startsWith("CHUNK:")) {}

                // Si es un mensaje de texto común o del sistema
                else {
                    int idx = msg.indexOf(": ");
                    if (idx != -1) {
                        String sender = msg.substring(0, idx);
                        String body = msg.substring(idx + 2);
                        boolean isOwn = sender.equals(data.getUsername());
                        ImageIcon avatar = avatars.getOrDefault(sender, data.getAvatar());
                        layout.insertMessage(sender, body, avatar, isOwn);
                    } else {
                        layout.insertSystemMessage(msg); // mensaje sin remitente, del sistema
                    }
                }
            } catch (BadLocationException e) {
                e.printStackTrace();
            }
        });
    }

    /**
     * Muestra un diálogo para guardar un archivo recibido en el disco del usuario.
     * @param name Nombre sugerido del archivo
     * @param bytes Contenido del archivo
     */
    private void saveFile(String name, byte[] bytes) {
        FileDialog fd = new FileDialog(
            (Frame) SwingUtilities.getWindowAncestor(this),
            "Guardar archivo", FileDialog.SAVE
        );
        fd.setFile(name); // Sugerencia de nombre
        fd.setVisible(true);
        String dir = fd.getDirectory();
        String file = fd.getFile();
        if (dir != null && file != null) {
            try (FileOutputStream fos = new FileOutputStream(new File(dir, file))) {
                fos.write(bytes); // Guarda el archivo
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(
                    this,
                    "Error guardando: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    /**
     * Desconecta el cliente cerrando el socket TCP.
     */
    public void disconnect() {
        client.disconnect();
    }
}
