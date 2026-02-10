package com.diana.Chat.PSP.common;

/**
 * Enumeración que define los tipos de mensajes que pueden intercambiarse 
 * entre el cliente y el servidor en el sistema de chat.
 *
 * Esta enumeración permite identificar de forma clara y segura qué tipo 
 * de mensaje se está manejando: conexión, salida, texto, archivo, etc.
 * 
 * @author Diana Duta
 */
public enum MessageType {

    /** 
     * Indica que un usuario se ha unido al chat. 
     * Se puede usar para notificar al resto de usuarios o mostrar un mensaje de bienvenida.
     */
    JOIN,

    /** 
     * Indica que un usuario ha abandonado el chat.
     * Sirve para limpiar recursos, eliminarlo del listado o notificar al resto.
     */
    LEAVE,

    /** 
     * Mensaje de texto estándar enviado por un usuario.
     * Se muestra en el área de conversación.
     */
    TEXT,

    /** 
     * Representa un archivo enviado por un usuario.
     * El contenido se espera en formato Base64 (texto codificado).
     */
    FILE
}


