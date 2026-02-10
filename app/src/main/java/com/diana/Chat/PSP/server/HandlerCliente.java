package com.diana.Chat.PSP.server;

import java.io.*;
import java.net.Socket;
import java.util.*;
import java.util.Base64;

/**
 * Clase encargada de gestionar un cliente conectado al servidor.
 * Procesa mensajes de texto, archivos y avatares, incluyendo fragmentación
 * y reconstrucción de archivos grandes (CHUNK). 
 * Cada cliente se ejecuta en su propio hilo para permitir múltiples conexiones concurrentes. 
 * @author Diana Duta
 */
public class HandlerCliente implements Runnable {
    //-----------------------------------------------
    // CAMPOS
    //-----------------------------------------------

    /** Socket TCP que representa la conexión con el cliente. */
    private Socket socket;

    /** Referencia al servidor principal, para hacer broadcast. */
    private ChatServer server;

    /** Flujo de entrada para leer mensajes del cliente. */
    private BufferedReader in;

    /** Flujo de salida para enviar mensajes al cliente. */
    private PrintWriter out;

    /** Nombre del usuario conectado. */
    private String nombre;

    /**
     * Mapa que acumula los fragmentos (chunks) de archivos grandes por reconstruir.
     * La clave es "usuario:archivo" y el valor es la lista de trozos.
     */
    private final Map<String, List<byte[]>> incomingChunks = new HashMap<>();

    //-----------------------------------------------
    // CONSTRUCTOR
    //-----------------------------------------------
    /**
     * Constructor que inicializa la conexión con el cliente.
     *
     * @param socket Socket asociado al cliente.
     * @param server Referencia al servidor al que pertenece este cliente.
     */
    public HandlerCliente(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
        try {
            in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    //-----------------------------------------------
    // MÉTODOS
    //-----------------------------------------------
    /**
     * Método que se ejecuta en un hilo separado para atender a este cliente.
     * Lee mensajes del cliente y decide cómo procesarlos.
     */
    @Override
    public void run() {
        try {
            // Lee el nombre de usuario (lo primero que envía el cliente tras conectarse)
            nombre = in.readLine();

            // Notifica a todos los usuarios que alguien se ha unido
            server.broadcast(nombre + " se ha unido al chat");

            String line;

            // Bucle de escucha principal
            while ((line = in.readLine()) != null) {

                // -----------------------------
                // Manejo de fragmentos (CHUNK)
                // -----------------------------
                if (line.startsWith("CHUNK:")) {
                    String[] p = line.split(":", 6); // Se esperan 6 partes
                    String user     = p[1];                  // Nombre del usuario
                    String filename = p[2];                  // Nombre del archivo
                    int idx         = Integer.parseInt(p[3]); // Índice del fragmento
                    int total       = Integer.parseInt(p[4]); // Número total de fragmentos
                    byte[] data     = Base64.getDecoder().decode(p[5]); // Datos del fragmento

                    String key = user + ":" + filename;

                    // Crea o recupera la lista de fragmentos para este archivo
                    incomingChunks
                            .computeIfAbsent(key, k -> new ArrayList<>(Collections.nCopies(total, null)))
                            .set(idx, data); // Guarda el fragmento en la posición correspondiente

                    List<byte[]> parts = incomingChunks.get(key);

                    if (total > 1) {
                        // Al emisor: confirma que se ha enviado un fragmento
                        this.send(String.format(
                                "[Sistema] Trozo %d/%d enviado (%d bytes)",
                                idx + 1, total, data.length));

                        // A los demás: notifica recepción de un fragmento
                        server.broadcastExcept(
                                String.format("[Sistema] Trozo %d/%d recibido", idx + 1, total),
                                this
                        );
                    }

                    // Si todos los fragmentos han sido recibidos
                    if (!parts.contains(null)) {
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        for (byte[] part : parts) baos.write(part); // Une todos los trozos
                        byte[] full = baos.toByteArray(); // Archivo reconstruido
                        incomingChunks.remove(key); // Limpia del mapa

                        // Mensajes de estado
                        if (total > 1) {
                            this.send("[Sistema] Hecho");
                            server.broadcastExcept(
                                    "[Sistema] Reconstruyendo y mostrando archivo...",
                                    this
                            );
                        }

                        // Envía el archivo completo ya reconstruido a todos los clientes
                        String b64full = Base64.getEncoder().encodeToString(full);
                        server.broadcast("FILE:" + user + ":" + filename + ":" + b64full);

                        if (total > 1) {
                            this.send("[Sistema] Envío de \"" + filename + "\" completado");
                            server.broadcastExcept(
                                    "[Sistema] Archivo \"" + filename + "\" recibido correctamente",
                                    this
                            );
                        }
                    }

                    continue; // Pasa al siguiente mensaje
                }

                // -----------------------------
                // Archivos completos y avatares
                // -----------------------------
                if (line.startsWith("FILE:") || line.startsWith("AVATAR:")) {
                    server.broadcast(line); // Transmite a todos tal cual
                } else {
                    // -----------------------------
                    // Mensaje de texto normal
                    // -----------------------------
                    server.broadcast(nombre + ": " + line);
                }
            }

        } catch (IOException ignored) {
            // Error silencioso al desconectarse
        } finally {
            // Al salir: eliminar cliente y notificar a todos
            server.removeClient(this);
            server.broadcast(nombre + " ha abandonado el chat");
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    /**
     * Envía un mensaje al cliente actual.
     *
     * @param msg Mensaje que se desea enviar.
     */
    public void send(String msg) {
        out.println(msg);
    }
}
