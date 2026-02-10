package com.diana.Chat.PSP.client;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.Socket;
import java.util.Arrays;
import java.util.Base64;
import java.util.function.Consumer;
import com.diana.Chat.PSP.client.LoginData;

/**
 * Clase principal del cliente de chat. Se conecta al servidor, 
 * envía mensajes y recibe datos en segundo plano.
 * También gestiona el envío de imágenes (avatar y archivos).
 * @author Diana Duta
 */
public class ClientChat {
    //-----------------------------------------------
    // CAMPOS
    //-----------------------------------------------
    // Socket de red para comunicarse con el servidor
    private Socket socket;

    // Para leer texto desde el servidor
    private BufferedReader in;

    // Para enviar texto al servidor
    private PrintWriter out;

    // Tamaño máximo de cada trozo de archivo (64 KB)
    private static final int MAX_CHUNK = 64 * 1024;
    
    //Monitor para proteger el envío concurrente
    private final Object sendLock = new Object();
    
    //-----------------------------------------------
    // MÉTODOS
    //-----------------------------------------------

    /**
     * Se conecta al servidor con los datos del usuario y prepara el canal de comunicación.
     * @param data Objeto con IP, puerto, usuario y avatar.
     * @param onReceive Función que se llama cuando llega un mensaje del servidor.
     * @throws java.io.IOException
     */
    public void connect(LoginData data, Consumer<String> onReceive) throws IOException {
        // Conectamos al servidor usando IP y puerto dados
        socket = new Socket(data.getServerIp(), data.getServerPort());

        // ENTRADA: Prepa para leer desde el servidor
        in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        // SALIDA: Prepa para enviar datos al servidor
        out = new PrintWriter(socket.getOutputStream(), true);

        // Envia nombre de usuario al servidor
        out.println(data.getUsername());

        // Procesa y envia el avatar como imagen PNG en Base64:
        Image img = data.getAvatar().getImage(); // obtiene imagen como Image
        BufferedImage bimg = new BufferedImage(
            img.getWidth(null), 
            img.getHeight(null),
            BufferedImage.TYPE_INT_ARGB
        );
        Graphics2D g = bimg.createGraphics(); // prepara para dibujar sobre el BufferedImage
        g.drawImage(img, 0, 0, null); // dibuja la imagen original dentro del BufferedImage
        g.dispose(); // libera el contexto gráfico

        // Escribe la imagen como PNG en un array de bytes
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(bimg, "png", baos);

        // Codifica los bytes en Base64 para poder enviarlos como texto
        String b64avatar = Base64.getEncoder().encodeToString(baos.toByteArray());

        // Envia el avatar codificado al servidor con un formato especial
        out.println("AVATAR:" + data.getUsername() + ":" + b64avatar);

        // Crea un hilo secundario que lee constantemente lo que llega del servidor
        new Thread(() -> {
            try {
                String line;
                // Mientras haya datos, los pasamos al callback onReceive
                while ((line = in.readLine()) != null) {
                    onReceive.accept(line);
                }
            } catch (IOException ignored) {} // ignora errores de desconexión
        }, "ClientReader").start(); // nombra el hilo como "ClientReader"
    }

    /**
     * Envía un mensaje al servidor.
     * Si es un archivo (FILE:…), lo trocea si es necesario.
     * @param msg String contenido del mensaje
     */
    public void sendMessage(String msg) {
        // Si no hay conexión, no hacemos nada
        if (out == null) return;
        
        //Monitor aplicado a toda la operación de escritura
        synchronized (sendLock) {
            try {
                // Si es un archivo
                if (msg.startsWith("FILE:")) {
                    // Espera formato: FILE:usuario:filename:base64data
                    String[] parts = msg.split(":", 4);
                    String user     = parts[1];
                    String filename = parts[2];
                    byte[] full     = Base64.getDecoder().decode(parts[3]); // decodificamos los bytes

                    // Calcula cuántos trozos se necesitan
                    int totalChunks = (full.length + MAX_CHUNK - 1) / MAX_CHUNK;

                    // Si cabe en un solo mensaje, se tal cual
                    if (totalChunks <= 1) {
                        out.println(msg);
                        return;
                    }

                    // Si hay que trocearlo:
                    for (int i = 0; i < totalChunks; i++) {
                        int start = i * MAX_CHUNK;
                        int end   = Math.min(full.length, start + MAX_CHUNK);
                        byte[] chunk = Arrays.copyOfRange(full, start, end); // corta el trozo
                        String b64chunk = Base64.getEncoder().encodeToString(chunk); // lo codifica

                        // Envia el trozo con el formato CHUNK:<usuario>:<nombre>:<num>:<total>:<datos>
                        out.println(String.format(
                                "CHUNK:%s:%s:%d:%d:%s",
                                user, filename, i, totalChunks, b64chunk
                        ));
                    }
                } else {
                    // Si es un mensaje de texto o comando tipo AVATAR
                    out.println(msg);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * Desconecta del servidor cerrando el socket.
     */
    public void disconnect() {
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {} // ignora errores al cerrar
    }
}
