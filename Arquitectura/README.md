# Diagrama de Arquitectura — Peluditos Pet Chile (Entrega 4)

**Proyecto:** Peluditos Pet Chile
**Herramienta utilizada:** Mermaid Live Editor

El diagrama representa la arquitectura actualizada de la solución integrada en la Entrega 4.

## Componentes de la solución

- Interfaz web del cliente y panel de la emprendedora.
- Servicio Java Jakarta REST con Jersey y Grizzly, puerto 7072.
- Flowable OSS 7.2.0 sobre Apache Tomcat, puerto 8080.
- Proceso BPMN TO-BE.
- Base de datos SQLite para clientes, mascotas, seguimiento comercial y promociones.
- Base de datos H2 para la persistencia de Flowable.
- Configuración externa mediante variables de entorno.

## External Workers

- W1: Registrar cliente y mascota.
- W2: Actualizar seguimiento comercial.
- W3: Validar clientes elegibles.
- W4: Registrar resultados de promociones.
- W5: Consultar promociones pendientes.

## Inicio automático en Windows

Se incorporó una mejora que facilita el inicio de la aplicación mediante el archivo Abrir-Peluditos.cmd.

El procedimiento permite:

- Iniciar Tomcat cuando no está activo.
- Verificar la disponibilidad de Flowable.
- Configurar las variables de entorno.
- Iniciar Jakarta REST y verificar su respuesta HTTP 200.
- Iniciar los External Workers.
- Abrir el panel de la emprendedora en el navegador.

Se amplió el tiempo de espera de Jakarta para facilitar la primera ejecución en computadores nuevos.

## Archivos incluidos

### Entrega 4 — Arquitectura vigente

- [Imagen del diagrama](Arquitectura_Peluditos_Entrega4.png)
- [Código fuente Mermaid](Arquitectura_Peluditos_Entrega4.mmd)

### Entrega 3 — Arquitectura anterior

- [Imagen del diagrama](Arquitectura_Peluditos_Entrega3.png)
- [Código fuente Mermaid](Arquitectura_Peluditos_Entrega3.mmd)
