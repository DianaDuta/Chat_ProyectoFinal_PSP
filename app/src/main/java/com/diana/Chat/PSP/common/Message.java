package com.diana.Chat.PSP.common;

import java.awt.TrayIcon.MessageType;
import java.io.Serializable;

/**
 * Un mensaje de chat: tipo, remitente y texto (o payload en Base64).
 * @author Diana Duta
 */
public class Message implements Serializable {
    //---------------------------------------------
    //CAMPOS
    //---------------------------------------------
    private MessageType type;
    private String user;
    private String payload; // texto o filename|datosBase64
    
    //---------------------------------------------
    //CONSTRUCTOR
    //---------------------------------------------
    /**
    * Crea un nuevo mensaje con tipo, usuario y contenido.
    * 
    * @param type Tipo del mensaje (por ejemplo: TEXT, FILE, AVATAR, CHUNK...).
    *             Se utiliza para identificar qué tipo de acción representa el mensaje. 
    * @param user Nombre del usuario que envía el mensaje.
    *             Es el remitente del mensaje, y puede usarse tanto en el cliente como en el servidor
    *             para identificar quién ha enviado la información.
    * @param payload Contenido del mensaje. Puede ser texto plano, un archivo codificado en base64,
    *                una cadena JSON o datos binarios convertidos.
    */
    public Message(MessageType type, String user, String payload) {
        this.type = type;
        this.user = user;
        this.payload = payload;
    }
    
    //---------------------------------------------
    // GETTERS
    //---------------------------------------------
    public MessageType getType()    { return type; }
    public String      getUser()    { return user; }
    public String      getPayload() { return payload; }
}