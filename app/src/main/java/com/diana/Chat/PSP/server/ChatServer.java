package com.diana.Chat.PSP.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Clase principal del servidor de chat.
 * Se encarga de aceptar conexiones entrantes desde clientes y distribuir los mensajes
 * entre ellos usando una lista de `HandlerCliente`.
 * Es un servidor multiusuario que lanza un hilo por cada cliente conectado.
 * @author Diana Duta
 */
public class ChatServer {
    //-----------------------------------------------
    // CAMPOS
    //-----------------------------------------------

    /** Puerto en el que escucha el servidor. */
    private int port;

    /** Conjunto de clientes conectados, sincronizado para uso entre múltiples hilos. */
    private Set<HandlerCliente> clients = Collections.synchronizedSet(new HashSet<>());

    //-----------------------------------------------
    // CONSTRUCTOR
    //-----------------------------------------------
    
    /**
     * Constructor del servidor.
     *
     * @param port Puerto TCP por el que el servidor escuchará conexiones entrantes.
     */
    public ChatServer(int port) {
        this.port = port;
    }

    //-----------------------------------------------
    // MÉTODOS
    //-----------------------------------------------
    
    /**
     * Inicia el servidor en el puerto indicado y acepta conexiones de clientes.
     * Por cada conexión entrante, lanza un nuevo hilo `HandlerCliente` para gestionarlo.
     * 
     * Este método bloquea indefinidamente escuchando nuevos clientes.
     */
    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Servidor iniciado en puerto " + port);

            // Bucle infinito: espera clientes indefinidamente
            while (true) {
                Socket socket = serverSocket.accept(); // Acepta conexión entrante
                HandlerCliente handler = new HandlerCliente(socket, this); // Crea manejador
                clients.add(handler); // Añade a la lista de clientes activos
                new Thread(handler).start(); // Lanza hilo para manejar al cliente
            }

        } catch (IOException e) {
            System.err.println("Error en el servidor: " + e.getMessage());
        }
    }

    /**
     * Envía un mensaje a todos los clientes conectados.
     *
     * @param message Mensaje que se va a enviar a todos.
     */
    public void broadcast(String message) {
        synchronized (clients) {
            for (HandlerCliente client : clients) {
                client.send(message);
            }
        }
    }

    /**
     * Envía un mensaje a todos los clientes conectados,
     * excepto al que se indica como `exclude`.
     *
     * @param message Mensaje a enviar.
     * @param exclude Cliente al que no se le enviará el mensaje.
     */
    public void broadcastExcept(String message, HandlerCliente exclude) {
        synchronized (clients) {
            for (HandlerCliente client : clients) {
                if (client != exclude) {
                    client.send(message);
                }
            }
        }
    }

    /**
     * Elimina un cliente del conjunto de clientes conectados.
     * Normalmente se llama cuando un cliente se desconecta.
     *
     * @param handler Cliente a eliminar.
     */
    public void removeClient(HandlerCliente handler) {
        clients.remove(handler);
    }

    /**
     * Método principal del programa.
     * Lanza una instancia de ChatServer en el puerto por defecto (12345).
     * Puedes modificar el valor directamente o adaptarlo para recibir argumentos desde consola.
     *
     * @param args Argumentos desde línea de comandos (no utilizados aquí).
     */
    public static void main(String[] args) {
        int puerto = 12345;  // Puerto por defecto
        new ChatServer(puerto).start(); // Se inicia el servidor
    }
}

