# Diseño del Club Deportivo Séneca para el Proyecto 3

La aplicación del Grupo 5 ofrece en Swing los recorridos deportivos, administrativos y comerciales de la consola. El administrador puede consultar las tablas del Proyecto 2 y cuatro visualizaciones calculadas a partir de los datos del club. El inicio de sesión, las operaciones del dominio y la persistencia JSON se comparten entre las interfaces.

## Arranque y datos de trabajo

En Eclipse, importa el repositorio como proyecto Java y ejecuta `club.ClubDeportivoSeneca` como **Java Application**, con la raíz del proyecto como directorio de trabajo. El proyecto usa Java 17 o superior y referencia `lib/jfreechart-1.5.5.jar` mediante `.classpath`. Las credenciales y los datos operativos se leen de `persistencia/current`.

Cada cierre de sesión descarta la navegación y el carrito de esa cuenta. Los cambios confirmados siguen disponibles en memoria al entrar con otra cuenta. **Guardar y salir** escribe la persistencia y cierra la ventana cuando termina. En las instalaciones que conservan el JSON inicial, el administrador puede preparar la tienda desde **Gestión comercial → Catálogo y códigos** e **Inventario**. El argumento `--consola` inicia el adaptador del Proyecto 2 para comparar recorridos.

## Arquitectura y decisiones de diseño

- **Arranque y sesión.** `ClubDeportivoSeneca` carga el estado del club y proporciona `Autenticador` y `GestorTienda`. `AplicacionSwing` abre `VentanaPrincipal` en el hilo de eventos de Swing. La ventana usa `CardLayout` para alternar acceso, sesión y progreso de guardado. `SesionActual` verifica el rol en las operaciones del dominio.
- **Navegación.** Cada rol ve módulos en pestañas y usa diálogos para confirmar una operación. Los paneles comparten selectores, formularios y tablas. La navegación del administrador comienza en Reportes del club. El usuario vuelve al mismo módulo si el guardado falla y puede reintentarlo.
- **Flujos compartidos.** `PanelCompras` sirve a socios y empleados. `PanelTorneos` comparte la ficha, el historial y las posiciones entre roles. Las acciones se habilitan según el estado del torneo y el permiso de la cuenta. `PanelMisTurnos` usa las mismas consultas para entrenador y fisioterapeuta.
- **Reportes.** `PanelReportesClub` reúne `PanelGraficas` y `PanelConsultasDeportivas`. Los paneles de JFreeChart transforman las agregaciones de `DatosGraficas` en conjuntos de datos de cada gráfico. Las tablas llaman a `SesionActual` y `ConsultasAdministrativas`. Al volver a Reportes se recalcula la vista seleccionada sobre el estado vigente.
- **Persistencia.** `PersistenciaClubJson` administra la carga y la publicación de los archivos JSON. La ventana ejecuta el guardado en un `SwingWorker` para mantener visible el estado de la operación. Una sesión nueva registra qué convocados pertenecían a cada equipo al momento de la convocatoria. El gráfico estima las sesiones antiguas sin esa asociación usando la nómina actual.

## Diagramas de clases

El archivo editable reúne las tres vistas UML. Cada vista agrupa las clases por paquete y mantiene disponibles los enlaces de dependencia en la capa **Dependencias de uso**. [Modelo de clases del club](../UML_ClubDeportivoSeneca_actual.drawio)

| Vista | Contenido |
| --- | --- |
| Clases detalladas del sistema | Clases, interfaces, enumeraciones y tipos anidados de producción con atributos, constructores, métodos y relaciones. |
| Sistema de alto nivel | Vista compacta de las mismas clases, con el dominio, la aplicación, la persistencia y los adaptadores de consola. |
| Interfaz Swing y dominio | Paneles, diálogos, componentes comunes y dependencias con autenticación, casos de uso, reportes y datos. |

## Cobertura de los recorridos del Proyecto 2

| Cuenta | Recorridos en Swing |
| --- | --- |
| Todas | Inicio de sesión, tratamiento de credenciales inválidas, cierre de sesión y guardado al salir. |
| Socio | Fecha de nacimiento, inscripción a equipos y academias, dorsal y posición, ranking, reservas, prácticas, asistencia y estadísticas propias. Torneos, tienda, cafetería y puntos y bonos. |
| Entrenador | Programación de entrenamientos, convocados, asistencia, evaluación, estadísticas de partidos, marcador oficial, sanciones y disponibilidad. Turnos, torneos e inscripción de equipos, compras y sugerencias. |
| Fisioterapeuta | Turnos y solicitudes, inscripción y retiro de torneos de personas, tienda, cafetería, beneficios y sugerencias. |
| Administrador | Gestión de equipos y socios, competencias y partidos, planificación de turnos, torneos, existencias, sugerencias, reportes de ventas y consultas deportivas. |

Las consultas detalladas abarcan resultados de partidos, registros de asistencia, rankings individuales, historial de reservas y sesiones de entrenamiento. El reporte de ventas consolida tienda y cafetería por día, semana o mes. El alcance deportivo conserva las operaciones del dominio disponibles en la entrega anterior. El cierre con actualización de ELO de una práctica, el marcador de un partido interno y la adjudicación automática de premios quedan como evoluciones del dominio.

## Visualizaciones

| Visualización | Datos y filtros |
| --- | --- |
| Pastel de resultados | Victorias, derrotas y empates de un equipo en competencias universitarias y torneos internos con resultado. Filtros de deporte, equipo, año y competencia. |
| Barras de rendimiento | Suma de una métrica por jugador del equipo para partidos internos o competencias universitarias. Filtros de deporte, equipo, estadística y tipo de partido. |
| Líneas de asistencia | Porcentaje de registros semanales del equipo marcados como asistencia o llegada tarde. Las semanas sin registros dejan un hueco. Filtros de deporte, equipo, número de semanas y fecha de corte inclusiva. |
| Mapa de calor | Conteo de inicios por día y hora en reservas, entrenamientos y partidos. Filtros de deporte, actividad y rango de fechas. |

La comparación del rendimiento de jugadores es la variante de barras elegida para el Proyecto 3. El reporte financiero separado utiliza los dos rubros respaldados por la persistencia comercial.

## Secuencias de las operaciones principales

1. **Inicio de sesión.** `PanelInicioSesion` entrega las credenciales a `Autenticador`. Si la autenticación es correcta, `VentanaPrincipal` recibe una `SesionActual` y crea los módulos del rol. Si hay un error, el formulario muestra el mensaje y conserva el acceso disponible para reintentar.
2. **Compra.** `PanelCatalogoCompras` mantiene los productos y cantidades por rubro. `DialogoConfirmarCompra` prepara una `Venta`, aplica el descuento y luego los puntos. `SesionActual` lleva la venta confirmada por el comprador a `GestorTienda`, donde se actualizan las existencias, el bono y el saldo. Al cancelar la revisión se libera la reserva del bono y se conserva el carrito.
3. **Asistencia y reserva.** El entrenador guarda la evaluación con `SesionActual.registrarEntrenamiento`. El socio crea la reserva con `SesionActual.reservarInstalacion`. Al cambiar al rol de administrador se pueden verificar ambos registros en las tablas y en sus visualizaciones. Tras guardar y reiniciar, las consultas leen el estado reconstruido del JSON.
4. **Guardado.** `VentanaPrincipal` solicita confirmación y llama a `ClubDeportivoSeneca.close()` en segundo plano. El resultado vuelve al hilo de eventos. La interfaz se cierra tras el guardado o restaura la vista anterior para reintentar.

## Verificación

Las pruebas JUnit cubren autenticación, reglas del dominio, ventas y persistencia. También verifican que una convocatoria inválida deje libre la instalación, que la asistencia conserve el equipo original tras cambiar una nómina y que un traslado fallido preserve las existencias. Los recorridos en Swing se prueban con copias temporales de los datos y cuentas de prueba para recorrer los cuatro roles, confirmar y cancelar operaciones y comprobar la persistencia después de recargar.

## Anexo de uso de inteligencia artificial generativa

En esta conversación se usó Codex para comparar el lienzo con los enunciados y la consola, proponer la arquitectura Swing, generar y revisar las clases de interfaz, adaptar operaciones de sesión y persistencia, preparar pruebas y actualizar el UML y este documento. Los cambios de lógica incluyeron las asociaciones históricas de convocatoria, la agregación de asistencia y el traslado de inventario a una ubicación vacía. El anexo registra esta conversación y las actividades que se verificaron en el repositorio.

### Prompts de esta conversación

1. «Por favor revisa si estos mockups cumplen con todos los requerimienot sfuncionales y con todo lo que hace la consola, pero trasladado a interfaz grafica, y que cumplan los lineamientos establecidos en el pdf:»
2. «pero toca cambiar algo de la logica o esto son desiciones unicamente de la interfaz grafica?»
3. «por favor, revisa los ultimos cambios, mira como estan ehcas las grficas,y en bas e a eso, haz un plan inicial de como montar todas las clases de la interfaz grafica»
4. «listo, empeiza con la primera parte»
5. «sigue con la sifueinte fase»
6. «perfecto. Sigue con la sigueionte fase»
7. «continua donde te quedatse»
8. «continua con la sigueinte fase»
9. «haz pull y luego push»
10. «termina con la ultima fase»
