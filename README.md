#SWING STUDIO - editor visual de interfaces Java Swing
=======================================================
Compilar:   javac *.java
Ejecutar:   java SwingStudio          (Java 8 o superior, sin librerías externas)

QUÉ HACE
- Paleta (contenedores, layouts, componentes), árbol Structure, tabla Properties y lienzo,
  como en tu ejemplo. Pestañas Design / Source abajo.
- Soltar: arrastra un componente de la paleta al lienzo, o haz clic en él y luego clic en el lienzo.
- Absolute layout: arrastrar para mover, 8 puntos para redimensionar, flechas = 1 px (Shift = 10 px).
- Flow / Border / Grid / GridBag / Box: arrastra un componente a otra posición o a otro contenedor
  (Border elige región, GridBag elige celda). Clic derecho = menú contextual.
- Los items de "Layouts" cambian el layout del contenedor seleccionado.
- Deshacer/rehacer, copiar/cortar/pegar/duplicar, vista previa (F5).

INTERFAZ SEPARADA DEL DISEÑO
- Interfaz = qué componentes hay y dónde  -> Mi.ui.json  -> genera  Mi.java
- Diseño   = colores, fuentes, bordes      -> Mi.theme.json -> genera MiTheme.java
- "Estilos..." edita el diseño. Un estilo llamado JButton/JLabel/JPanel... se aplica a todos los
  componentes de ese tipo; los demás (p. ej. "primario") se asignan a un componente concreto.
- Diseño > Aplicar tema predefinido (Claro / Oscuro / Océano) cambia todo el aspecto sin tocar la interfaz.
- Mi.java llama a MiTheme.apply(this): puedes cambiar o borrar MiTheme.java sin tocar Mi.java.

NO INCLUYE (todavía): menús (JMenuBar), CardLayout/SpringLayout/MigLayout, eventos (listeners).
