# Adivina el animal — IA simbólica con árboles de decisión

Juego de consola en Java que **adivina el animal** que piensa el usuario mediante preguntas de
Sí/No y que **aprende** cuando falla: sustituye la hoja fallida por una pregunta nueva que separa
al animal desconocido del que había adivinado. La base de conocimiento es un árbol de decisión
binario que persiste en JSON y crece con cada partida perdida.

- **Java 11+** (probado con JDK 20) · **Maven** · **Gson 2.10.1** · **JUnit 5**
- 20 animales precargados, 19 preguntas, 62 pruebas automatizadas
- Simulador reproducible del experimento de aprendizaje incremental

## Inicio rápido

```bash
mvn clean package
java -jar target/adivina-el-animal-1.0.0.jar
```

Menú:

```
1. Jugar
2. Ver estadisticas
3. Ver base de conocimiento (arbol)
4. Salir
```

## Estructura

```
.
├── pom.xml
├── INFORME.md                     Memoria completa del proyecto
├── data/base_conocimiento.json    Base persistida (se amplía al jugar)
├── docs/experimento/              Métricas y transcripción de la partida
└── src
    ├── main/java/edu/adivina/animal/
    │   ├── Main.java              Menú y ciclo de vida
    │   ├── model/                 Node, DecisionTree
    │   ├── logic/                 Game
    │   ├── stats/                 Statistics
    │   ├── persistence/           KnowledgeBase, KnowledgeSnapshot, DefaultKnowledge
    │   ├── ui/                    ConsoleIO, EndOfInputException
    │   └── experiment/            Simulador del experimento
    └── test/java/edu/adivina/animal/
        ├── DecisionTreeTest.java
        ├── KnowledgeBaseTest.java
        ├── StatisticsTest.java
        ├── GameTest.java
        ├── ConsoleIOTest.java
        └── ExperimentTest.java
```

## Comandos útiles

```bash
mvn test                                                  # pruebas
java -jar target/adivina-el-animal-1.0.0.jar mi_base.json # base alternativa
mvn -q dependency:build-classpath -Dmdep.outputFile=cp.txt
java -cp "target/classes:$(cat cp.txt)" edu.adivina.animal.experiment.ExperimentReportRunner
```

En Windows cambia `:` por `;` en el classpath.

## Cómo probar el aprendizaje

1. Copia la base: `cp data/base_conocimiento.json /tmp/base_antes.json`.
2. Juega pensando en un animal que no esté (p. ej. *foca*).
3. Cuando falle, indica el animal y una pregunta que lo distinga del adivinado.
4. Comprueba que el archivo crece: `grep -c '"animal"' data/base_conocimiento.json` (21).
5. Vuelve a jugar con el mismo animal: ahora acierta.

El detalle paso a paso está en la sección 5 de [`INFORME.md`](INFORME.md).

## Formato de persistencia

JSON (Gson), elegido frente a la serialización nativa de Java por ser legible, editable, estable
ante refactorizaciones y apto para control de versiones. La escritura es atómica y un archivo
corrupto se aparta como `*.corrupto-<timestamp>` antes de regenerar la base.

## Limitaciones

El sistema es un clasificador simbólico determinista de dominio cerrado: no es una IA general, el
conocimiento está sesgado por el usuario y el árbol puede desequilibrarse si las preguntas
aportadas no discriminan. Análisis completo en la sección 3.2 del informe.
