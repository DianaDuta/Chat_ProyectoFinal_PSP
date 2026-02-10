# CHAT PSP - SISTEMA DE MENSAJERÍA CLIENTE-SERVIDOR

Aplicación de chat multihilo desarrollada en Java mediante Sockets TCP, implementando transmisión de archivos fragmentada y gestión de usuarios concurrentes.

![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?style=flat&logo=java&logoColor=white)
![Swing](https://img.shields.io/badge/GUI-Swing-red?style=flat)
![Status](https://img.shields.io/badge/Estado-Terminado-success?style=flat)

## Descripción

Este proyecto ha sido desarrollado como trabajo final para la asignatura de **Programación de Servicios y Procesos (PSP)** del CFGS DAM.

El objetivo principal es la implementación de un sistema de comunicación en tiempo real que demuestre el dominio de los conceptos fundamentales de la programación en red y concurrente en Java. La aplicación permite a múltiples usuarios conectarse a un servidor centralizado para intercambiar mensajes de texto, imágenes y archivos de gran tamaño, gestionando la concurrencia mediante hilos independientes.

A diferencia de un chat básico, este sistema implementa un protocolo propio sobre TCP para la reconstrucción de archivos binarios y la sincronización de metadatos de usuario (avatares).

## Características Técnicas

El sistema está construido íntegramente en Java y destaca por las siguientes implementaciones:

* **Arquitectura Cliente-Servidor:** Uso de la clase `java.net.Socket` y `ServerSocket`. El servidor actúa como nodo de difusión (broadcast), reenviando los paquetes recibidos a todos los sockets conectados.
* **Concurrencia y Multihilo:**
    * **Servidor:** Implementa un modelo de hilo por cliente (`HandlerCliente` implements `Runnable`). Esto asegura que la transferencia de un archivo pesado por parte de un usuario no bloquee el chat para el resto.
    * **Cliente:** Desacoplamiento de la interfaz gráfica (EDT) y la lógica de red mediante hilos en segundo plano ("ClientReader") para la escucha asíncrona de mensajes.
* **Protocolo de Capa de Aplicación:** Definición de cabeceras de texto para interpretar el flujo de datos:
    * `CHUNK:` Algoritmo de fragmentación para dividir archivos grandes en bloques de 64KB, permitiendo su reensamblaje en el servidor sin desbordar la memoria.
    * `FILE:` / `AVATAR:` Codificación de binarios a Base64 para su transmisión segura a través del flujo de texto.
* **Persistencia Local:** Uso de `java.nio.file` en la clase `CacheManager` para almacenar y recuperar el historial de conexiones (IP/Puerto/Nick) en un fichero local oculto.
* **Interfaz Gráfica Swing:** Diseño avanzado con `JTextPane` y `StyledDocument` para renderizar burbujas de chat dinámicas y previsualización de imágenes.

## Funcionalidades del Sistema

* **Gestión de Sesión:** Ventana de login con selección de avatar personalizado y recuperación de datos de conexión previos desde caché.
* **Transferencia de Archivos Robusta:** Capacidad para enviar cualquier tipo de archivo. El sistema fragmenta el archivo en el origen y lo reconstruye en el destino, notificando el progreso.
* **Interfaz de Pestañas:** El cliente (`ChatWindow`) permite gestionar la visualización de la conversación en un entorno organizado.
* **Identidad Visual:** Sincronización automática de avatares entre todos los usuarios conectados al ingresar a la sala.

## Estructura del Proyecto

El código fuente se organiza bajo el paquete `com.diana.Chat.PSP`, separando claramente las responsabilidades en tres capas:
```text
src/
└── com/
    └── diana/
        └── Chat/
            └── PSP/
                │
                ├── client/                       # Lógica de Cliente e Interfaz Gráfica
                │   ├── ClientChat.java           # Lógica de red (Sockets, Base64, Threads).
                │   ├── ChatWindow.java           # JFrame principal con sistema de pestañas.
                │   ├── ConversationPanel.java    # Controlador de la sesión de chat.
                │   ├── ConversationLayout.java   # Renderizado visual de mensajes y burbujas.
                │   ├── LoginDialog.java          # Diálogo modal de acceso.
                │   ├── LoginData.java            # Modelo de datos de usuario.
                │   └── CacheManager.java         # Gestión de persistencia (I/O ficheros).
                │
                ├── server/                       # Lógica del Servidor
                │   ├── ChatServer.java           # Socket Server principal y pool de conexiones.
                │   └── HandlerCliente.java       # Hilo de gestión individual (Protocolo CHUNK).
                │
                └── common/                       # Clases de utilidad compartida
                    ├── Message.java              # Objeto de transferencia de datos.
                    └── MessageType.java          # Enumerado de tipos de eventos.
```
## Instalación y Ejecución

### Requisitos Previos
* Java Development Kit (JDK): Versión 8 o superior.
* Conexión de red (o localhost para pruebas locales).

### Ejecución del Servidor
1.  Localizar la clase `com.diana.Chat.PSP.server.ChatServer`.
2.  Ejecutar el método `main`. El servidor abrirá el puerto **12345** y quedará a la espera de conexiones entrantes.

### Ejecución del Cliente
1.  Localizar la clase `com.diana.Chat.PSP.client.ChatWindow`.
2.  Ejecutar el método `main`.
3.  En el diálogo de inicio:
    * Seleccionar un Avatar.
    * Introducir Nickname.
    * Introducir IP del servidor (usar `127.0.0.1` si es local).
    * Introducir Puerto (`12345`).

## Autora

**Diana Duta**
Desarrolladora junior de Aplicaciones Multiplataforma.
Proyecto final para el módulo de Programación de Servicios y Procesos.
