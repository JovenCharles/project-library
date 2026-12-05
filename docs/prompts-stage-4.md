# AI Prompt Log — Stage 4

Model used: **GPT-5.6 Sol**

## Prompt 1

**Prompt**

> ¿Cómo empezamos el Stage 4 y qué deberíamos implementar primero para preparar el benchmark?

**Files changed**

- Ninguno.

---

## Prompt 2

**Prompt**

> ¿Dónde debería crear `BenchmarkSeed.java` y qué debe generar para cumplir con el dataset de benchmark?

**Files changed**

- `../src/main/java/cl/ucn/disc/arqsist/library/bench/BenchmarkSeed.java`

---

## Prompt 3

**Prompt**

> ¿Qué tengo que agregar al `build.gradle` para crear la tarea `seedBench` y fijar la memoria de la JVM?

**Files changed**

- `../build.gradle`

---

## Prompt 4

**Prompt**

> ¿Cómo modifico `App.java` para que use la variable de entorno `DB_URL` y mantenga `database.db` como valor por defecto?

**Files changed**

- `../src/main/java/cl/ucn/disc/arqsist/library/App.java`

---

## Prompt 5

**Prompt**

> ¿Qué debería agregar al `.gitignore` para no subir la base de datos de benchmark?

**Files changed**

- `../.gitignore`

---

## Prompt 6

**Prompt**

> Ya ejecuté `seedBench`. ¿Cómo verifico que se hayan creado correctamente `database-bench.db` y `book-ids.csv`?

**Files changed**

- Ninguno.

---

## Prompt 7

**Prompt**

> ¿Cómo inicio la aplicación usando `database-bench.db` después de ejecutar `installDist`?

**Files changed**

- Ninguno.

---

## Prompt 8

**Prompt**

> ¿Cómo verifico si ApacheBench está instalado en Windows?

**Files changed**

- Ninguno.

---

## Prompt 9

**Prompt**

> ¿Qué versión de Apache para Windows debería descargar para poder usar `ab.exe`?

**Files changed**

- Ninguno.

---

## Prompt 10

**Prompt**

> Ya tengo `ab.exe` funcionando. ¿Cómo hago el warm-up de `GET /books` antes de comenzar las mediciones?

**Files changed**

- Ninguno.

---

## Prompt 11

**Prompt**

> ¿Qué comandos tengo que ejecutar con ApacheBench para medir concurrencias 1, 10, 50 y 100?

**Files changed**

- `../docs/bench/baseline/ab-books-c1-run1.txt`
- `../docs/bench/baseline/ab-books-c1-run2.txt`
- `../docs/bench/baseline/ab-books-c1-run3.txt`
- `../docs/bench/baseline/ab-books-c10-run1.txt`
- `../docs/bench/baseline/ab-books-c10-run2.txt`
- `../docs/bench/baseline/ab-books-c10-run3.txt`
- `../docs/bench/baseline/ab-books-c50-run1.txt`
- `../docs/bench/baseline/ab-books-c50-run2.txt`
- `../docs/bench/baseline/ab-books-c50-run3.txt`
- `../docs/bench/baseline/ab-books-c100-run1.txt`
- `../docs/bench/baseline/ab-books-c100-run2.txt`
- `../docs/bench/baseline/ab-books-c100-run3.txt`

---

## Prompt 12

**Prompt**

> ¿Cómo interpreto los resultados de ApacheBench y qué métricas necesito guardar para el informe?

**Files changed**

- Ninguno.

---

## Prompt 13

**Prompt**

> No tengo JMeter instalado. ¿Qué versión debo descargar para realizar las pruebas del Stage 4?

**Files changed**

- Ninguno.

---

## Prompt 14

**Prompt**

> Ya abrí JMeter. ¿Cómo creo el Thread Group y qué valores debo usar para threads, ramp-up y duration?

**Files changed**

- `../docs/bench/library.jmx`

---

## Prompt 15

**Prompt**

> ¿Cómo configuro `HTTP Request Defaults` para usar `localhost` y el puerto 7070 desde propiedades de JMeter?

**Files changed**

- `../docs/bench/library.jmx`

---

## Prompt 16

**Prompt**

> ¿Cómo agrego el encabezado `Accept-Encoding: gzip` al plan de JMeter?

**Files changed**

- `../docs/bench/library.jmx`

---

## Prompt 17

**Prompt**

> ¿Cómo configuro `CSV Data Set Config` para leer los identificadores desde `book-ids.csv` usando la variable `bookId`?

**Files changed**

- `../docs/bench/library.jmx`

---

## Prompt 18

**Prompt**

> ¿Cómo agrego en JMeter los requests para `GET /books`, `GET /books/{id}`, `GET /members` y `GET /loans/overdue`?

**Files changed**

- `../docs/bench/library.jmx`

---

## Prompt 19

**Prompt**

> ¿Dónde agrego `Summary Report` y `Aggregate Report` en JMeter?

**Files changed**

- `../docs/bench/library.jmx`

---

## Prompt 20

**Prompt**

> ¿Dónde guardo el Test Plan de JMeter para que quede dentro del proyecto?

**Files changed**

- `../docs/bench/library.jmx`

---

## Prompt 21

**Prompt**

> ¿Cómo ejecuto JMeter en modo no gráfico con `-n` para hacer el warm-up?

**Files changed**

- Ninguno.

---

## Prompt 22

**Prompt**

> El warm-up de JMeter terminó sin errores. ¿Cómo ejecuto las tres mediciones para concurrencia 1 y genero los archivos `.jtl` y los reportes HTML?

**Files changed**

- `../docs/bench/baseline/results-c1-run1.jtl`
- `../docs/bench/baseline/results-c1-run2.jtl`
- `../docs/bench/baseline/results-c1-run3.jtl`
- `../docs/bench/baseline/report-c1-run1/`
- `../docs/bench/baseline/report-c1-run2/`
- `../docs/bench/baseline/report-c1-run3/`

---

## Prompt 23

**Prompt**

> Las tres mediciones de concurrencia 1 salieron bien. ¿Qué comandos uso ahora para concurrencia 10?

**Files changed**

- `../docs/bench/baseline/results-c10-run1.jtl`
- `../docs/bench/baseline/results-c10-run2.jtl`
- `../docs/bench/baseline/results-c10-run3.jtl`
- `../docs/bench/baseline/report-c10-run1/`
- `../docs/bench/baseline/report-c10-run2/`
- `../docs/bench/baseline/report-c10-run3/`

---

## Prompt 24

**Prompt**

> Las pruebas con concurrencia 10 terminaron sin errores. ¿Cómo sigo con concurrencia 50?

**Files changed**

- `../docs/bench/baseline/results-c50-run1.jtl`
- `../docs/bench/baseline/results-c50-run2.jtl`
- `../docs/bench/baseline/results-c50-run3.jtl`
- `../docs/bench/baseline/report-c50-run1/`
- `../docs/bench/baseline/report-c50-run2/`
- `../docs/bench/baseline/report-c50-run3/`

---

## Prompt 25

**Prompt**

> ¿Qué comandos uso para ejecutar las tres mediciones de JMeter con concurrencia 100?

**Files changed**

- `../docs/bench/baseline/results-c100-run1.jtl`
- `../docs/bench/baseline/report-c100-run1/`

---

## Prompt 26

**Prompt**

> JMeter está mostrando errores con 100 threads. ¿Es válida esa corrida o debo repetirla?

**Files changed**

- Ninguno.

---

## Prompt 27

**Prompt**

> Volví a ejecutar concurrencia 100 y todavía aparecen errores. ¿Cómo puedo revisar qué tipo de error está ocurriendo?

**Files changed**

- Ninguno.

---

## Prompt 28

**Prompt**

> Con los resultados de ApacheBench y JMeter, ¿qué técnica de optimización conviene elegir entre paginación, compresión y caché?

**Files changed**

- Ninguno.

---

## Prompt 29

**Prompt**

> ¿Qué debe contener el informe `benchmark-stage-4.md` según la pauta?

**Files changed**

- `../docs/benchmark-stage-4.md`

