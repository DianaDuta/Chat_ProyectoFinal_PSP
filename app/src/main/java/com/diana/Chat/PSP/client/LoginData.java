package com.diana.Chat.PSP.client;

import javax.swing.ImageIcon;

/**
 * Clase que representa los datos necesarios para iniciar sesión en el chat:
 * nombre de usuario, avatar, IP del servidor y puerto de conexión.
 * @author Diana Duta
 */
public class LoginData {
    //-----------------------------------------------
    // CAMPOS
    //-----------------------------------------------
    private final String username;     // Nombre de usuario
    private final ImageIcon avatar;    // Imagen del avatar
    private final String serverIp;     // Dirección IP del servidor
    private final int serverPort;      // Puerto del servidor

    //-----------------------------------------------
    // CONSTRUCTOR
    //-----------------------------------------------

    /**
     * Constructor que inicializa todos los campos del usuario.
     * @param username Nombre del usuario
     * @param avatar Avatar del usuario como ImageIcon
     * @param serverIp Dirección IP del servidor al que conectarse
     * @param serverPort Puerto del servidor
     */
    public LoginData(String username, ImageIcon avatar, String serverIp, int serverPort) {
        this.username   = username;
        this.avatar     = avatar;
        this.serverIp   = serverIp;
        this.serverPort = serverPort;
    }

    //-----------------------------------------------
    // GETTERS
    //-----------------------------------------------

    /**
     * @return Nombre de usuario
     */
    public String getUsername() {
        return this.username;
    }

    /**
     * @return Avatar del usuario
     */
    public ImageIcon getAvatar() {
        return this.avatar;
    }

    /**
     * @return Dirección IP del servidor
     */
    public String getServerIp() {
        return this.serverIp;
    }

    /**
     * @return Puerto del servidor
     */
    public int getServerPort() {
        return this.serverPort;
    }
}
