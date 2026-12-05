# Informe de rendimiento de la API REST

## 1. Objetivo e hipótesis

El objetivo de la Etapa 4 es establecer una línea base de rendimiento reproducible para la API REST de Project Library y analizar el comportamiento de la aplicación a medida que aumenta la cantidad de solicitudes concurrentes.

Los endpoints REST evaluados son:

- `GET /books`
- `GET /books/{id}`
- `GET /members`
- `GET /loans/overdue`

La hipótesis principal es que la implementación actual de `GET /books` se vuelve progresivamente más costosa a medida que aumenta la concurrencia, debido a que el endpoint retorna la colección completa de libros. El dataset de benchmark contiene 10.000 libros, por lo que cada solicitud requiere leer y serializar un conjunto de resultados considerable.

A partir de la línea base, la paginación se identifica como una técnica apropiada de optimización, ya que permite reducir la cantidad de libros retornados por `GET /books`, el tamaño de la respuesta y el trabajo necesario para su serialización.

---

## 2. Entorno de ejecución

| Elemento | Valor |
|---|---|
| Sistema operativo | Windows |
| CPU | AMD Ryzen 7 5700X 8-Core Processor |
| RAM | 16 GB |
| Java | OpenJDK Temurin 21.0.12.1 LTS |
| Gradle | 9.7.1 |
| JVM flags | `-Xms512m -Xmx512m` |
| Javalin | 7.2.3 |
| JMeter | 5.6.3 |
| ApacheBench | ApacheBench 2.3 / Apache HTTP Server 2.4 |
| Base de datos | SQLite |
| Dataset | 10.000 libros, 1.000 miembros, 5.000 préstamos y 1.000 reservas |
| Puerto | 7070 |

La aplicación y las herramientas de generación de carga fueron ejecutadas en el mismo equipo. Por este motivo, los resultados absolutos representan el comportamiento de este entorno particular y deben utilizarse principalmente para realizar comparaciones relativas.

---

## 3. Dataset

Se generó un dataset específico para las pruebas de rendimiento mediante la tarea Gradle `seedBench`.

El dataset contiene:

- 10.000 libros.
- 1.000 miembros.
- 5.000 préstamos.
- 1.000 reservas.

La base de datos utilizada para las pruebas se encuentra en:

`database-bench.db`

Los identificadores de libros utilizados por JMeter se encuentran en:

`docs/bench/book-ids.csv`

La aplicación fue modificada para permitir seleccionar la base de datos mediante la variable de entorno `DB_URL`.

Para ejecutar las pruebas se utilizó:

```text
DB_URL=jdbc:sqlite:database-bench.db
```

De esta manera, las pruebas de rendimiento permanecen separadas de la base de datos habitual de la aplicación.

---

## 4. Metodología

Se utilizaron dos herramientas para generar carga sobre la API:

1. ApacheBench (`ab`), utilizado como prueba rápida de rendimiento.
2. Apache JMeter 5.6.3, utilizado como herramienta principal de pruebas de carga.

Los niveles de concurrencia evaluados fueron:

- 1
- 10
- 50
- 100

Para cada nivel de concurrencia se utilizó el siguiente protocolo:

1. Iniciar el servidor.
2. Ejecutar una prueba de calentamiento o *warm-up*.
3. Descartar los resultados del warm-up.
4. Ejecutar tres mediciones con ApacheBench.
5. Ejecutar tres mediciones con JMeter.
6. Mantener la evidencia generada dentro de `docs/bench/baseline/`.

Las herramientas enviaron el encabezado:

```text
Accept-Encoding: gzip
```

ApacheBench utilizó conexiones persistentes mediante la opción `-k`.

El plan de pruebas de JMeter se encuentra almacenado en:

`docs/bench/library.jmx`

El plan contiene:

- un `Thread Group`;
- `HTTP Request Defaults`;
- `HTTP Header Manager`;
- `CSV Data Set Config`;
- `GET /books`;
- `GET /books/${bookId}`;
- `GET /members`;
- `GET /loans/overdue`;
- `Summary Report`;
- `Aggregate Report`.

JMeter fue ejecutado utilizando el modo de línea de comandos con la opción `-n`, evitando así el consumo adicional de recursos generado por la interfaz gráfica.

---

## 5. Resultados de línea base

### 5.1 Resultados de ApacheBench

Se realizaron tres ejecuciones de ApacheBench para cada nivel de concurrencia.

La siguiente tabla utiliza la mediana de las tres ejecuciones.

| Concurrencia | RPS mediana | RPS mínimo | RPS máximo | p50 mediana (ms) | p95 mediana (ms) | p99 mediana (ms) | Errores |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 47,15 | 45,04 | 47,60 | 21 | 23 | 29 | 0% |
| 10 | 16,62 | 16,27 | 17,18 | 597 | 661 | 706 | 0% |
| 50 | 15,42 | 14,91 | 16,43 | 3228 | 3567 | 3705 | 0% |
| 100 | 15,64 | 15,02 | 15,65 | 6367 | 7037 | 7417 | 0% |

Durante las pruebas, una respuesta representativa de `GET /books` presentó un tamaño aproximado de 82.888 bytes.

### 5.2 Mediciones individuales de ApacheBench

| Concurrencia | Ejecución | RPS | p50 (ms) | p95 (ms) | p99 (ms) | Solicitudes fallidas |
|---:|---:|---:|---:|---:|---:|---:|
| 1 | 1 | 45,04 | 23 | 25 | 29 | 0 |
| 1 | 2 | 47,15 | 21 | 23 | 29 | 0 |
| 1 | 3 | 47,60 | 21 | 23 | 26 | 0 |
| 10 | 1 | 17,18 | 579 | 634 | 667 | 0 |
| 10 | 2 | 16,62 | 597 | 661 | 706 | 0 |
| 10 | 3 | 16,27 | 610 | 684 | 727 | 0 |
| 50 | 1 | 16,43 | 3015 | 3340 | 3568 | 0 |
| 50 | 2 | 15,42 | 3228 | 3567 | 3705 | 0 |
| 50 | 3 | 14,91 | 3327 | 3732 | 3932 | 0 |
| 100 | 1 | 15,02 | 6626 | 7244 | 7488 | 0 |
| 100 | 2 | 15,65 | 6345 | 7037 | 7417 | 0 |
| 100 | 3 | 15,64 | 6367 | 7023 | 7250 | 0 |

Los resultados muestran que el throughput disminuye considerablemente al aumentar la concurrencia desde 1 hasta 10 solicitudes simultáneas.

A partir de ese punto, incrementar la concurrencia no produce un aumento relevante en las solicitudes procesadas por segundo. Sin embargo, la latencia continúa aumentando considerablemente.

Esto indica la presencia de un cuello de botella en el procesamiento de `GET /books`.

---

## 6. Resultados de JMeter

Las mediciones con JMeter fueron ejecutadas correctamente para niveles de concurrencia de 1, 10 y 50 threads.

En dichos niveles las ejecuciones finalizaron sin errores.

Con una concurrencia de 100 threads, en cambio, comenzaron a aparecer errores diferentes de cero.

Durante distintos intentos se observaron tasas de error aproximadas entre 1% y 7%.

De acuerdo con el protocolo de medición, una ejecución con una tasa de errores superior a 0% debe considerarse inválida para calcular la mediana final.

Por este motivo, los resultados de concurrencia 100 se mantienen únicamente como evidencia del comportamiento observado y no se utilizan como una medición válida para el cálculo principal.

Este comportamiento indica que la aplicación comienza a alcanzar un límite de estabilidad cercano a 100 solicitudes concurrentes dentro del entorno utilizado.

Los archivos `.jtl` y los reportes HTML generados se encuentran almacenados en:

`docs/bench/baseline/`

En los reportes de JMeter se debe utilizar específicamente la fila correspondiente a `GET /books`, ya que la fila `Total` combina los cuatro endpoints presentes en el plan de pruebas.

---

## 7. Técnica de optimización seleccionada

### Paginación

La técnica seleccionada para mejorar el rendimiento es la paginación del endpoint `GET /books`.

La línea base demuestra que la latencia aumenta considerablemente a medida que crece la concurrencia.

Con ApacheBench, el p95 pasa de solamente 23 ms con una concurrencia de 1 a:

- 661 ms con concurrencia 10;
- 3567 ms con concurrencia 50;
- 7037 ms con concurrencia 100.

Al mismo tiempo, el throughput se mantiene aproximadamente entre 15 y 17 solicitudes por segundo después de concurrencia 10.

El endpoint actualmente retorna la colección completa de 10.000 libros, provocando una cantidad elevada de lectura y serialización en cada solicitud.

La paginación aborda directamente este problema al limitar el número de elementos retornados por solicitud.

La métrica principal establecida para esta técnica es el p95 de `GET /books` con una concurrencia de 50 usuarios.

El objetivo establecido por la pauta es obtener una reducción mínima de 20% en esta métrica.

Como métrica secundaria, también se espera una disminución importante del tamaño de las respuestas.

---

## 8. Comparación before/after

Al momento de finalizar las mediciones de línea base aún no se había completado una nueva ronda de pruebas posterior a la implementación de la técnica de optimización.

Por este motivo, no se incluyen valores estimados o artificiales.

| Concurrencia | RPS baseline | RPS after | p95 baseline (ms) | p95 after (ms) | Bytes baseline | Bytes after |
|---:|---:|---:|---:|---:|---:|---:|
| 1 | 47,15 | N/D | 23 | N/D | ~82.888 | N/D |
| 10 | 16,62 | N/D | 661 | N/D | ~82.888 | N/D |
| 50 | 15,42 | N/D | 3567 | N/D | ~82.888 | N/D |
| 100 | 15,64 | N/D | 7037 | N/D | ~82.888 | N/D |

---

## 9. Análisis de resultados

### Throughput según concurrencia

```text
Baseline ApacheBench

Concurrencia       RPS
1                 47,15  ███████████████████████████████████████████████
10                16,62  █████████████████
50                15,42  ███████████████
100               15,64  ████████████████
```

El throughput disminuye fuertemente entre concurrencia 1 y concurrencia 10.

Aumentar la cantidad de solicitudes concurrentes desde 10 hasta 100 prácticamente no aumenta la cantidad de solicitudes procesadas por segundo.

Esto demuestra que el servidor alcanza rápidamente un punto de saturación.

### Latencia p95 según concurrencia

```text
Baseline ApacheBench

Concurrencia       p95
1                   23 ms
10                 661 ms   ████
50                3567 ms   ████████████████████
100               7037 ms   ███████████████████████████████████████
```

La latencia aumenta fuertemente mientras el throughput permanece prácticamente estable.

Por lo tanto, las solicitudes adicionales permanecen durante más tiempo esperando ser procesadas, pero no generan un aumento significativo en la capacidad total del sistema.

El comportamiento más crítico se observa en los niveles de concurrencia 50 y 100.

---

## 10. Amenazas a la validez

### Servidor y generador de carga en el mismo equipo

La API REST, SQLite, ApacheBench y JMeter fueron ejecutados en la misma máquina.

Por este motivo, todas las herramientas compiten por CPU y memoria.

Los resultados son más apropiados para realizar comparaciones relativas entre configuraciones que para estimar la capacidad absoluta de un ambiente productivo.

### Calentamiento de la JVM

La JVM utiliza compilación JIT para optimizar código durante la ejecución.

Para reducir el impacto de este comportamiento se ejecutaron pruebas de warm-up antes de las mediciones.

### Caché del sistema operativo

Las lecturas repetidas de SQLite pueden beneficiarse de la caché de archivos del sistema operativo.

Se utilizó la misma base de datos durante las mediciones para mantener las condiciones lo más constantes posible.

### Uso de localhost

Las pruebas se realizaron utilizando `localhost`.

Por esta razón, los resultados no incluyen latencia de red real.

### Overhead de JMeter

JMeter consume recursos adicionales durante la generación de carga.

Para reducir este impacto se utilizó exclusivamente en modo no gráfico mediante `-n` durante las pruebas medidas.

### Inestabilidad con 100 threads

Las pruebas de JMeter con 100 threads produjeron tasas de error superiores a cero.

Estas ejecuciones no cumplen las condiciones definidas para una corrida válida.

Sin embargo, constituyen evidencia de que el sistema alcanza un límite de estabilidad bajo cargas elevadas.

### Diferencias entre ApacheBench y JMeter

ApacheBench fue utilizado específicamente sobre `GET /books`.

El plan de JMeter contiene cuatro endpoints distintos.

Por este motivo, el throughput total mostrado por JMeter no puede compararse directamente con el throughput de ApacheBench.

Para el análisis del endpoint principal debe utilizarse la fila específica correspondiente a `GET /books`.

---

## 11. Conclusión

La Etapa 4 permitió establecer una línea base reproducible del rendimiento de la API REST de Project Library utilizando un dataset específico de 10.000 libros y dos herramientas de generación de carga.

ApacheBench completó todos los niveles evaluados sin solicitudes fallidas.

Los resultados muestran una limitación clara de escalabilidad en el endpoint `GET /books`.

Con concurrencia 1 se obtuvo una mediana de 47,15 solicitudes por segundo y un p95 de 23 ms.

Con concurrencia 50, el throughput disminuyó a 15,42 solicitudes por segundo mientras que el p95 aumentó hasta 3567 ms.

Finalmente, con concurrencia 100 el throughput permaneció prácticamente estable en 15,64 solicitudes por segundo, mientras que el p95 aumentó hasta 7037 ms.

Esto demuestra que aumentar la concurrencia no permite procesar más solicitudes por segundo, sino que principalmente aumenta el tiempo de espera de las solicitudes.

Los resultados de JMeter refuerzan esta conclusión. Las pruebas con 1, 10 y 50 threads pudieron completarse sin errores, mientras que con 100 threads comenzaron a registrarse tasas de error superiores a cero.

La línea base obtenida permite justificar la selección de paginación como técnica de optimización, debido a que actualmente `GET /books` retorna los 10.000 registros disponibles.

Limitar la cantidad de resultados retornados debería disminuir el trabajo de lectura y serialización, el tamaño de la respuesta y especialmente la latencia p95.

La comparación final before/after deberá completarse una vez implementada y medida la técnica seleccionada.

No se incorporaron resultados after estimados o artificiales en este informe.

---

## Apéndice: evidencia

### Configuración

Plan de JMeter:

`docs/bench/library.jmx`

Archivo de identificadores:

`docs/bench/book-ids.csv`

Base de datos:

`database-bench.db`

### Evidencia ApacheBench

Los resultados de ApacheBench se encuentran en:

`docs/bench/baseline/`

Incluyendo las mediciones para:

- concurrencia 1;
- concurrencia 10;
- concurrencia 50;
- concurrencia 100.

Cada nivel contiene tres ejecuciones medidas.

### Evidencia JMeter

Los resultados de JMeter se almacenan como archivos `.jtl` y reportes HTML dentro de:

`docs/bench/baseline/`

Las ejecuciones con concurrencia 100 que presentaron errores fueron conservadas únicamente como evidencia del límite observado y no como corridas válidas para calcular una mediana.