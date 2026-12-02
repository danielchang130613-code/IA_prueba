# Adivina el animal: árboles de decisión y aprendizaje simbólico incremental

**Proyecto:** juego de consola con IA simbólica
**Autor:** _[Nombre y apellidos]_
**Matrícula / grupo:** _[Matrícula]_
**Asignatura:** _[Inteligencia Artificial]_
**Docente:** _[Nombre del docente]_
**Fecha de entrega:** _[dd/mm/aaaa]_
**Repositorio:** _[URL del repositorio]_

---

## Resumen ejecutivo

Se desarrolló un juego de consola, «Adivina el animal», que representa el conocimiento sobre
animales mediante un **árbol de decisión binario**: cada nodo interno es una pregunta de Sí/No y
cada hoja es un animal. El sistema juega a adivinar el animal que piensa una persona recorriendo
el árbol con las respuestas del usuario y, cuando falla, **aprende de forma incremental**: sustituye
la hoja fallida por una pregunta nueva que separa al animal desconocido del que había adivinado.
La base inicial contiene **20 animales** y persiste en un archivo **JSON** que crece con cada fallo.
El proyecto incluye 62 pruebas automatizadas con JUnit 5, un simulador reproducible del experimento
de aprendizaje y esta memoria.

Los resultados del experimento (línea base de 100 partidas y tres fases de aprendizaje de 5 animales
cada una) muestran que **la tasa de acierto sobre animales nuevos pasa de 0 % a 100 % tras
aprenderlos**, que **el número medio de preguntas crece de 5,65 a 6,97** al pasar de 20 a 35 animales,
y que **el árbol se desequilibra** (equilibrio 0,50 → 0,42 en la fase 1) porque cada aprendizaje
inserta un nodo de profundidad 1 en lugar de reorganizar el árbol. Un control negativo con preguntas
ambiguas confirma el riesgo: con preguntas que no discriminan, la tasa de acierto sobre los animales
nuevos se queda en **0 %** y el árbol acumula preguntas repetidas.

---

## 1. Introducción

### 1.1 Problemática

Buena parte de los problemas de la inteligencia artificial consiste en **representar conocimiento
complejo con estructuras lo más simples posible**. Un experto humano en animales maneja decenas de
rasgos (medio, cobertura corporal, locomoción, alimentación, domesticación) que utiliza de forma
flexible y jerárquica. Si se intenta codificar ese conocimiento como una tabla de reglas
`if-else` anidados, el programa crece de forma inmanejable: cada animal nuevo obliga a reescribir
la estructura de control.

Los **árboles de decisión simbólicos** ofrecen una alternativa natural: el conocimiento se expresa
como una jerarquía de preguntas de Sí/No, la inferencia (deducción) es un simple descenso por el
árbol y la modificación del conocimiento se reduce a operaciones locales sobre los nodos. Este
proyecto explota exactamente esa propiedad para demostrar que **se puede simular el aprendizaje
humano** —preguntar, fallar, corregir y recordar— con una estructura de datos de pocas líneas.

### 1.2 Papel concreto de la IA

La IA del sistema no es conexionista ni estadística, sino **simbólica**:

1. **Representación del conocimiento**: un árbol binario de decisión cuyos nodos internos son
   predicados booleanos y cuyas hojas son conceptos (animales).
2. **Deducción**: dado un conjunto de respuestas, el sistema *infiere* un animal recorriendo el
   árbol desde la raíz hasta una hoja. Es un proceso de clasificación determinista y explicable:
   el sistema puede mostrar la secuencia exacta de preguntas que justifican su respuesta.
3. **Aprendizaje incremental**: cuando la inferencia falla, el sistema pide al usuario el concepto
   correcto y un predicado discriminante, y **refina localmente** el árbol sustituyendo la hoja
   errónea por un subárbol de tres nodos. No se reentrena nada ni se recalculan todos los parámetros:
   el conocimiento previo se conserva intacto.

Esta combinación —representación declarativa, inferencia por recorrido y aprendizaje por refinamiento
local— es la esencia de los primeros sistemas expertos y de los sistemas de adquisición de
conocimiento, y sigue siendo el modelo mental con el que se explican los árboles de decisión en los
cursos introductorios de IA.

### 1.3 Objetivos

- **Objetivo general:** construir un juego de consola completamente funcional que aprenda a
  clasificar animales mediante preguntas de Sí/No y que mejore su base de conocimiento al fallar.
- **Objetivos específicos:**
  1. Modelar formalmente el árbol de decisión y sus operaciones (recorrido, inserción, validación).
  2. Diseñar una base inicial coherente de 20 animales con jerarquía lógica.
  3. Persistir el árbol y las estadísticas en un formato legible que crezca con el uso.
  4. Validar la implementación con pruebas automatizadas (JUnit 5).
  5. Diseñar y ejecutar un experimento reproducible de aprendizaje incremental y analizar el
     crecimiento (o degeneración) del árbol.

---

## 2. Desarrollo

### 2.1 Modelación del problema

#### 2.1.1 Definición formal del árbol

Sea un árbol de decisión binario \(T = (V, E, r)\) donde:

- \(V = Q \cup A\) es el conjunto de nodos, con \(Q\) el conjunto de **preguntas** (nodos internos)
  y \(A\) el conjunto de **animales** (hojas), \(Q \cap A = \varnothing\).
- \(r \in V\) es la **raíz**.
- Cada nodo interno \(q \in Q\) tiene exactamente dos hijos: \(si(q)\) y \(no(q)\),
  correspondientes a las respuestas «sí» y «no» a la pregunta asociada.
- Cada hoja \(a \in A\) no tiene hijos.

Formalmente, el árbol se define recursivamente:

\[
T = \begin{cases}
a & a \in A \quad\text{(hoja: animal)}\\
\langle q,\; T_{si},\; T_{no} \rangle & q \in Q \quad\text{(nodo interno)}
\end{cases}
\]

Una **función de clasificación** \(f_T : \{sí,no\}^* \to A\) asigna a cada secuencia de respuestas
la hoja alcanzada. El árbol particiona el espacio de respuestas en tantas regiones como animales
hay: cada hoja define la conjunción de los literales del camino que la alcanza.

#### 2.1.2 Representación de estados

Durante una partida el **estado** es la tupla:

\[
s = \langle n,\; \vec{p},\; \vec{r} \rangle
\]

donde \(n \in V\) es el **nodo actual**, \(\vec{p} = (p_1,\dots,p_k)\) es la secuencia de preguntas
formuladas y \(\vec{r} = (r_1,\dots,r_k) \in \{sí,no\}^k\) la secuencia de respuestas dadas.
La transición de estado es:

\[
\delta(\langle n,\vec p,\vec r\rangle, b) =
\begin{cases}
\langle si(n),\ \vec p \cdot q(n),\ \vec r \cdot b\rangle & \text{si } n \in Q,\ b = sí\\
\langle no(n),\ \vec p \cdot q(n),\ \vec r \cdot b\rangle & \text{si } n \in Q,\ b = no\\
\text{estado final} & \text{si } n \in A
\end{cases}
\]

El estado es **final** cuando \(n\) es una hoja. En ese momento el sistema emite la salida
«creo que tu animal es \(n\)» y solicita confirmación.

En el código, este estado se materializa en `DecisionTree.Guess`, que guarda la hoja alcanzada, las
preguntas y las respuestas (ver `model/DecisionTree.java`). La transición se implementa en el bucle
`while (!current.isLeaf())` de `DecisionTree.guess(...)`.

#### 2.1.3 Representación de la salida y del aprendizaje

La **salida de una partida** es una tupla:

\[
\text{resultado} = \langle \hat a,\; k,\; \text{acierto}?,\; \Delta T \rangle
\]

siendo \(\hat a\) el animal adivinado, \(k = |\vec p|\) el número de preguntas, y \(\Delta T\) la
modificación del árbol (vacía si hubo acierto). Si el usuario indica que el animal pensado es
\(a^\* \neq \hat a\), el sistema solicita una pregunta \(q^\*\) tal que \(q^\*(a^\*) \neq q^\*(\hat a)\)
y realiza la transformación:

\[
\text{hoja}(\hat a) \;\longrightarrow\; \langle q^\*,\ a^\*,\ \hat a \rangle
\]

es decir, la hoja se convierte en un nodo interno cuyos hijos son el animal nuevo y el animal
previamente adivinado, ordenados según la respuesta correcta a \(q^\*\) para \(a^\*\). Esta operación
es **local**: solo afecta a un nodo y a sus dos hojas nuevas, y preserva todas las demás ramas. Es
por tanto aprendizaje incremental en el sentido estricto (no se reentrena el modelo completo).

Propiedades de la transformación:

- **Consistencia:** el animal anterior sigue siendo alcanzable (por la rama opuesta a la del nuevo).
- **Monotonía:** el número de animales aumenta exactamente en 1 y el de preguntas en 1.
- **No monotonía del rendimiento:** la profundidad media puede aumentar, de modo que el coste de
  clasificación de los animales antiguos puede crecer (ver §2.5).

### 2.2 Recolección de datos

#### 2.2.1 Base inicial precargada

No se usó un *dataset* externo: la base inicial se **construyó a mano** siguiendo una jerarquía
taxonómica elemental (medio → locomoción → clase → rasgo distintivo). La razón es que el problema
es de representación del conocimiento, no de ajuste estadístico: lo relevante es que las preguntas
sean **discriminantes** y que la jerarquía sea coherente.

La base (`persistence/DefaultKnowledge.java`) contiene 20 animales:

| Rama | Animales |
|------|----------|
| Acuáticos (7) | ballena, delfín, pingüino, pulpo, tortuga marina, tiburón, pez payaso |
| Voladores (3) | murciélago, águila, mariposa |
| Reptil (1) | serpiente |
| Mamíferos terrestres (7) | elefante, jirafa, león, tigre, perro, gato, caballo |
| Ave terrestre (1) | avestruz |
| Anfibio (1) | rana |

Las 19 preguntas del árbol inicial son, en orden de recorrido:

1. ¿Vive en el agua?
2. ¿Es un mamífero marino?
3. ¿Es mucho más grande que una persona?
4. ¿Es un ave?
5. ¿Tiene ocho brazos?
6. ¿Tiene caparazón?
7. ¿Es un pez grande con dientes afilados?
8. ¿Vuela?
9. ¿Es un mamífero?
10. ¿Es un ave rapaz?
11. ¿Tiene el cuerpo cubierto de escamas secas y se arrastra sin patas?
12. ¿Tiene plumas?
13. ¿Tiene cuatro patas y es un mamífero?
14. ¿Tiene trompa?
15. ¿Tiene el cuello muy largo?
16. ¿Es un felino?
17. ¿Tiene melena?
18. ¿Es un animal de compañía?
19. ¿Ladra?

Criterios de construcción:

- **Preguntas binarias y observables**, sin ambigüedad léxica («¿Vive en el agua?», no «¿Es
  acuático?»).
- **Discriminación efectiva**: cada pregunta separa al menos dos animales del subárbol donde se
  aplica; la comprobación es automática (`DecisionTree.duplicateQuestionCount()` y
  `ExperimentTest.initialTreeHasNoDuplicates`).
- **Coherencia biológica**: el pingüino cuelga de la rama acuática (es un ave que vive en el agua),
  el avestruz de la rama terrestre (ave que no vuela) y la rana de la rama terrestre de
  no-mamíferos.
- **Ausencia de duplicados**: 20 hojas con 20 nombres distintos, validado por
  `DecisionTree.validate()`.

#### 2.2.2 Formato del archivo de persistencia

Se eligió **JSON** con la biblioteca **Gson 2.10.1** (dependencia declarada en `pom.xml`). El
archivo por defecto es `data/base_conocimiento.json` y contiene:

```json
{
  "formato": "1.0",
  "guardado": "2026-12-02T16:27:49.772437573",
  "arbol": {
    "root": {
      "id": "n1",
      "question": "¿Vive en el agua?",
      "animal": null,
      "yesChild": { "...": "..." },
      "noChild": { "...": "..." }
    }
  },
  "estadisticas": {
    "played": 0, "hits": 0, "misses": 0,
    "totalQuestions": 0, "learnedAnimals": 0
  }
}
```

**Justificación frente a la serialización nativa de Java:**

| Criterio | JSON (Gson) | `ObjectOutputStream` |
|----------|-------------|----------------------|
| Legibilidad | Alta: se inspecciona y edita con cualquier editor | Nula: binario |
| Estabilidad ante refactorizaciones | Alta: se serializan campos, no nombres de clase | Baja: cambiar el paquete invalida el archivo |
| Compatibilidad entre versiones | Alta | Frágil (`serialVersionUID`, clases eliminadas) |
| Diffs en Git | Comprensibles | Inútiles |
| Edición manual para experimentar | Posible | Imposible |
| Dependencia externa | Gson (una) | Ninguna |

El coste de la dependencia externa se considera aceptable a cambio de las ventajas anteriores. La
escritura es **atómica** (archivo temporal + `Files.move` con `REPLACE_EXISTING`) para evitar
archivos truncados si el proceso se interrumpe. Si el archivo está corrupto o es inconsistente, se
renombra a `*.corrupto-<timestamp>` y se regenera la base por defecto: el juego nunca arranca en un
estado inválido.

#### 2.2.3 Limitaciones de los datos

1. **Conocimiento sesgado por el usuario.** Las preguntas que se añaden al árbol las escribe el
   usuario. Si un usuario considera que «los murciélagos son pájaros», el árbol aprenderá esa
   creencia; el sistema no tiene una fuente de verdad independiente.
2. **Vocabulario cerrado.** El sistema no genera preguntas: solo almacena las que recibe. No hay
   generalización entre preguntas equivalentes («¿tiene plumas?» y «¿está cubierto de plumas?» son
   nodos distintos).
3. **El árbol puede degenerar.** Al insertar siempre en una hoja, el árbol puede convertirse en una
   lista (profundidad \(O(n)\)) si el usuario aprende animales muy similares entre sí.
4. **Base inicial pequeña.** 20 animales bastan para demostrar el mecanismo, pero no cubren la
   diversidad del reino animal; la cobertura es cualitativamente sesgada hacia animales conocidos
   en el contexto hispanohablante.
5. **Una sola dimensión de conocimiento.** No hay probabilidades, ni pesos, ni aprendizaje a partir
   de grandes volúmenes de datos: el sistema es determinista y explicable, pero no estima
   incertidumbre.

### 2.3 Revisión bibliográfica

Los árboles de decisión son una de las representaciones más antiguas y transversales de la IA.
A continuación se resumen las referencias que fundamentan el diseño.

**Russell y Norvig (2021), _Artificial Intelligence: A Modern Approach_ (4.ª ed.).** Es la
referencia primaria del proyecto:

- **Capítulo 2 (Agentes inteligentes)** aporta el marco agente–entorno: el juego es un agente basado
  en objetivos cuyo entorno es el usuario; las percepciones son las respuestas Sí/No y las acciones
  son las preguntas y la propuesta de animal.
- **Capítulo 3 (Resolución de problemas por búsqueda)** justifica interpretar el recorrido del árbol
  como una búsqueda en un espacio de estados: el estado inicial es la raíz, las acciones son las
  respuestas, la prueba de objetivo es «alcanzar una hoja» y el coste del camino es el número de
  preguntas. La política de búsqueda es voraz y guiada por el árbol (no hay retroceso), lo que
  convierte el juego en una búsqueda con un único camino.
- **Capítulo 19 (Aprendizaje a partir de ejemplos)** describe los árboles de decisión inducidos por
  algoritmos como ID3 o C4.5, que eligen en cada nodo el atributo de mayor ganancia de información.
  Nuestro sistema **no induce** el árbol a partir de una tabla de datos: lo recibe del usuario y lo
  refina. La diferencia es deliberada y didáctica: el proyecto demuestra la vertiente *simbólica y
  de adquisición de conocimiento* del aprendizaje, no la vertiente estadística.
- **Capítulo 20 (Aprendizaje probabilístico)** se cita como contraste: un modelo bayesiano o una red
  neuronal asignarían probabilidades a los animales, mientras que este árbol produce una respuesta
  determinista y justificable mediante el camino de preguntas.
- **Capítulo 22 (Procesamiento del lenguaje natural) y capítulo 8 (Lógica de primer orden)** sirven
  de contrapunto: representar el conocimiento con lógica formal permitiría razonar sobre
  propiedades no previstas, pero exigiría un motor de inferencia mucho más complejo que el
  recorrido de un árbol.

**Sistemas expertos y adquisición de conocimiento.** Los sistemas expertos clásicos (MYCIN,
DENDRAL, XCON) demostraron que el conocimiento experto puede codificarse como reglas
`SI … ENTONCES …` y que el rendimiento depende críticamente de la **fase de adquisición de
conocimiento**, tradicionalmente el cuello de botella de estos sistemas. Nuestro juego es una
versión mínima y lúdica de ese proceso: el usuario actúa como ingeniero del conocimiento que, ante
un fallo, introduce la regla que faltaba. La estructura de árbol garantiza que cada regla nueva sea
consistente con las anteriores sin necesidad de un motor de coherencia global, algo que en un
sistema de reglas plano sí sería necesario.

**Juegos de adivinación y Akinator.** Akinator (2007) es el antecedente lúdico más conocido: adivina
personajes mediante preguntas y aprende de las partidas. La diferencia con este proyecto es de
escala y de modelo: Akinator mantiene un grafo ponderado con millones de personajes, estima la
probabilidad de cada candidato y elige la pregunta de mayor ganancia esperada; nuestro sistema usa
un árbol estrictamente binario y determinista, sin probabilidades, donde la pregunta la aporta el
usuario. El contraste resulta didáctico: ambos comparten la idea de «veinte preguntas», pero uno
optimiza la elección de preguntas con estadística y el otro se limita a almacenar conocimiento
simbólico.

**Juegos de las veinte preguntas y teoría de la información.** El juego clásico de las 20 preguntas
es el ejemplo canónico de búsqueda binaria sobre un espacio de conceptos: con \(n\) animales, un
árbol equilibrado necesita \(\lceil \log_2 n \rceil\) preguntas. Shannon (1948) formalizó la
relación entre preguntas y reducción de entropía, y ese criterio es el que los algoritmos de
inducción de árboles usan para elegir el atributo de cada nodo. Nuestro sistema no aplica ese
criterio —la pregunta la elige el usuario— y por eso el experimento mide precisamente la
**desviación respecto al óptimo** (columna «Equilibrio»).

**Aprendizaje incremental.** El concepto de aprendizaje incremental (actualizar el conocimiento sin
reprocesar todo lo aprendido) aparece en los trabajos sobre *concept learning* de los años ochenta
y en los sistemas de *knowledge acquisition* interactivos. La operación `learn` de este proyecto es
un caso mínimo: refinamiento de una hoja (*leaf refinement*), una de las transformaciones clásicas
en los árboles de decisión incrementales.

**Referencias completas**

1. Russell, S. y Norvig, P. (2021). *Artificial Intelligence: A Modern Approach* (4.ª ed.).
   Pearson. Capítulos 2, 3, 19, 20 y 22.
2. Mitchell, T. M. (1997). *Machine Learning*. McGraw-Hill. Capítulo 3 (árboles de decisión).
3. Quinlan, J. R. (1986). «Induction of Decision Trees». *Machine Learning*, 1(1), 81–106.
4. Shannon, C. E. (1948). «A Mathematical Theory of Communication». *Bell System Technical
   Journal*, 27, 379–423.
5. Jackson, P. (1999). *Introduction to Expert Systems* (3.ª ed.). Addison-Wesley.
6. Buchanan, B. G. y Shortliffe, E. H. (1984). *Rule-Based Expert Systems: The MYCIN Experiments*.
   Addison-Wesley.
7. Akinator. <https://en.akinator.com> (consultado en _[fecha]_).
8. Documentación de Gson 2.10.1. <https://github.com/google/gson> (consultado en _[fecha]_).
9. Documentación de JUnit 5. <https://junit.org/junit5/> (consultado en _[fecha]_).

### 2.4 Proyecto de programación

#### 2.4.1 Arquitectura y módulos

La aplicación sigue una arquitectura en capas con dependencias unidireccionales
(presentación → lógica → modelo; persistencia ↔ modelo):

```
edu.adivina.animal
├── Main.java                  Punto de entrada, menú, ciclo de vida y guardado
├── model/
│   ├── Node.java              Nodo (pregunta o animal) con sus dos hijos
│   └── DecisionTree.java      Recorrido, aprendizaje, métricas y dibujo ASCII
├── logic/
│   └── Game.java              Bucle de una partida: adivinar, comprobar, aprender
├── stats/
│   └── Statistics.java        Contadores y métricas derivadas
├── persistence/
│   ├── KnowledgeBase.java     Carga/guardado atómico en JSON, cuarentena de archivos rotos
│   ├── KnowledgeSnapshot.java DTO raíz del archivo (formato versionado)
│   └── DefaultKnowledge.java  Base inicial de 20 animales construida en código
├── ui/
│   ├── ConsoleIO.java         E/S con validación (s/n, rangos, texto no vacío)
│   └── EndOfInputException.java  Fin de entrada (Ctrl+D, tuberías)
└── experiment/
    ├── Traits.java            Vocabulario de rasgos y traducción pregunta ↔ rasgo
    ├── ExperimentReport.java  Tabla de métricas en Markdown
    └── ExperimentReportRunner.java  Simulador reproducible del experimento
```

Decisiones de ingeniería destacables:

- **Inyección de dependencias por constructor** en `Game` y `Main`: permiten jugar con un `ConsoleIO`
  simulado en los tests sin tocar `System.in`.
- **`DecisionTree.Answerer` como interfaz funcional**: el árbol no sabe si las respuestas vienen de
  una persona, de una lista de prueba o de un oráculo simulado. Esto habilita el experimento sin
  duplicar código.
- **Separación estricta entre modelo y persistencia**: `DecisionTree` no conoce Gson ni el sistema
  de archivos, lo que facilita las pruebas unitarias.
- **Errores explícitos**: `learn` valida animales duplicados, preguntas vacías y hojas incorrectas
  con `IllegalArgumentException`; `KnowledgeBase` nunca deja un archivo corrupto en su sitio.

#### 2.4.2 Diagrama de clases

```mermaid
classDiagram
    class Main {
        -ConsoleIO io
        -KnowledgeBase kb
        +main(String[] args)
        +runMenu()
        +playOnce()
        +showStatistics()
        +showKnowledgeBase()
        +saveQuietly()
    }

    class Game {
        -DecisionTree tree
        -Statistics stats
        -ConsoleIO io
        +play() Result
    }

    class Game.Result {
        +Outcome outcome
        +String guessedAnimal
        +String thoughtAnimal
        +int questions
    }

    class DecisionTree {
        -Node root
        +guess(Answerer) Guess
        +guessWithPath(List~Boolean~) Guess
        +learn(Node, String, String, boolean)
        +learnByAnimalName(...)
        +animalCount() int
        +questionCount() int
        +height() int
        +validate() List~String~
        +shape() Shape
        +toAscii() String
    }

    class Node {
        -String id
        -String question
        -String animal
        -Node yesChild
        -Node noChild
        +isLeaf() boolean
        +size() int
        +countLeaves() int
        +height() int
        +findLeaf(String) Node
    }

    class Statistics {
        -long played
        -long hits
        -long misses
        -long totalQuestions
        -long learnedAnimals
        +recordHit(int)
        +recordMiss(int)
        +hitRate() double
        +averageQuestions() double
    }

    class KnowledgeBase {
        -Path path
        -DecisionTree tree
        -Statistics statistics
        +load() boolean
        +save() void
        +bootstrap() void
    }

    class KnowledgeSnapshot {
        -String formatVersion
        -String savedAt
        -DecisionTree tree
        -Statistics statistics
    }

    class DefaultKnowledge {
        +buildTree() DecisionTree$
    }

    class ConsoleIO {
        -BufferedReader reader
        -PrintStream out
        +askYesNo(String) boolean
        +readMenuOption(int,int,String) int
        +readNonEmpty(String) String
        +parseYesNo(String) Boolean$
    }

    Main --> ConsoleIO
    Main --> KnowledgeBase
    Main --> Game
    Game --> DecisionTree
    Game --> Statistics
    Game --> ConsoleIO
    DecisionTree *-- Node
    DecisionTree ..> DecisionTree.Answerer
    KnowledgeBase --> DecisionTree
    KnowledgeBase --> Statistics
    KnowledgeBase ..> KnowledgeSnapshot
    KnowledgeBase ..> DefaultKnowledge
```

#### 2.4.3 Diagrama de flujo del juego

```mermaid
flowchart TD
    A([Inicio]) --> B[Cargar base_conocimiento.json]
    B -->|existe y es válido| C[Menú principal]
    B -->|no existe o corrupto| B2[Regenerar base de 20 animales]
    B2 --> C
    C --> D{Opción}
    D -->|1 Jugar| E[n = raíz; preguntas = 0]
    E --> F{¿n es hoja?}
    F -->|no| G[Mostrar pregunta de n]
    G --> H[Leer respuesta s/n validada]
    H --> I[Avanzar a hijo sí o no; preguntas++]
    I --> F
    F -->|sí| J["Proponer animal de n"]
    J --> K{¿Acierta?}
    K -->|sí| L[Registrar acierto] --> C
    K -->|no| M[Pedir animal pensado]
    M --> N{¿Ya existe en la base?}
    N -->|sí| O[Registrar fallo sin aprender] --> C
    N -->|no| P[Pedir pregunta discriminante y respuesta para el nuevo animal]
    P --> Q[Sustituir hoja por nodo con dos hojas]
    Q --> R[Registrar fallo y aprendizaje]
    R --> S[Guardar JSON en disco]
    S --> C
    D -->|2 Estadísticas| T[Mostrar contadores y métricas] --> C
    D -->|3 Base de conocimiento| U[Mostrar árbol ASCII y lista de animales] --> C
    D -->|4 Salir| V[Guardar JSON y despedirse]
    V --> W([Fin])
```

#### 2.4.4 Decisiones de implementación relevantes

1. **Aprendizaje in situ.** `DecisionTree.learn` transforma el propio nodo hoja en nodo interno
   (`setAnimal(null)`, `setQuestion(...)`, asignación de hijos) en lugar de sustituirlo en el padre.
   Esto simplifica el código y evita tener que localizar el padre, a costa de que `Node` sea mutable.
2. **Normalización de la entrada.** `normalizeName` pasa a minúsculas y colapsa espacios;
   `normalizeQuestion` añade `¿` y `?` si faltan y elimina comillas decorativas. Así se evitan
   duplicados por diferencias de formato.
3. **Salida UTF-8 explícita.** `Main` envuelve `System.out` en un `PrintStream` UTF-8 para que las
   tildes y los signos de interrogación se vean correctamente en consolas Windows (cp1252).
4. **Fin de entrada controlado.** Si la entrada se agota (Ctrl+D o una tubería), se lanza
   `EndOfInputException`; `Main` la captura, guarda la base y termina. Sin esto, los bucles de
   validación girarían indefinidamente.
5. **Guardado tras cada aprendizaje.** Además del guardado al salir y del *shutdown hook*, cada
   partida que aprende guarda inmediatamente: el conocimiento no se pierde si el proceso muere.

#### 2.4.5 Pruebas automatizadas

62 pruebas JUnit 5 en seis clases. `ConsoleIOTest` es parametrizada: sus 12 casos de `parseYesNo`
se ejecutan como pruebas individuales, por lo que el recuento de la suite es mayor que el numero de
métodos anotados.

| Clase | Qué cubre |
|-------|-----------|
| `DecisionTreeTest` (15 métodos) | Recorrido Sí/No, orden de preguntas, inserción de animales, orientación de la rama, aprendizaje repetido, validaciones, métricas de forma, normalización, ASCII |
| `KnowledgeBaseTest` (7 métodos) | Base por defecto sin archivo, ida y vuelta JSON, preservación de la forma del árbol, archivo corrupto en cuarentena, directorios inexistentes, persistencia de estadísticas |
| `StatisticsTest` (6 métodos) | Contadores, tasa de acierto, media de preguntas, valores extremos, reset y copia |
| `GameTest` (6 métodos) | Partida ganada, partida perdida con aprendizaje, segunda partida acertada, animal ya conocido, respuesta inválida reintentada, base completa jugable |
| `ConsoleIOTest` (6 métodos) | `parseYesNo` válido/inválido/nulo, repetición de preguntas, rango de menú, texto no vacío |
| `ExperimentTest` (8 métodos) | Reproducibilidad, estructura de la tabla, 0 % sin aprender, 100 % tras aprender, crecimiento del árbol, colapso con preguntas ambiguas, traducción de rasgos |

Resultado de la última ejecución: **62 pruebas, 62 correctas, 0 fallos**.

### 2.5 Descripción del experimento

#### 2.5.1 Diseño

El experimento no compara algoritmos, sino que mide **el efecto del aprendizaje incremental** sobre
la calidad de la clasificación y sobre la forma del árbol. Para que sea reproducible se sustituye al
usuario humano por un **oráculo simulado** (`ExperimentReportRunner`): cada animal tiene un conjunto
de rasgos y el oráculo responde a cada pregunta del árbol según el rasgo correspondiente. La semilla
es fija (`20261202L`), de modo que dos ejecuciones producen exactamente la misma tabla
(`ExperimentTest.experimentIsReproducible`).

**Protocolo:**

1. **Fase 0 — línea base.** 100 partidas con los 20 animales iniciales (5 por animal).
2. **Fases 1–3 — aprendizaje.** En cada fase se presentan 5 animales desconocidos:
   - **Medición «a» (antes):** 3 partidas por animal nuevo *sin* haberlo aprendido. Se espera 0 %
     de acierto: el árbol no puede proponer un animal que no contiene.
   - **Aprendizaje:** por cada fallo, el usuario simulado aporta la primera pregunta del vocabulario
     que separa el animal nuevo del adivinado y que no está ya en el camino recorrido.
   - **Medición «b» (después, lote):** 3 partidas por animal del lote, ya aprendido.
   - **Medición «c» (después, base completa):** 3 partidas por cada animal del árbol.
3. **Fase 4 — control negativo.** Se aprenden 10 animales con una pregunta que no discrimina
   («¿Es un animal conocido?», siempre «sí») para reproducir el caso de un usuario que no aporta
   información útil.

**Métricas registradas:** número de animales, de preguntas, de preguntas repetidas, altura,
profundidad media de las hojas, índice de equilibrio (altura ideal / altura real), aciertos, fallos,
tasa de acierto y preguntas por partida.

**Ejecución:**

```bash
mvn -q clean package
java -cp target/classes edu.adivina.animal.experiment.ExperimentReportRunner
```

Salida completa en `docs/experimento/metricas_experimento.txt`.

#### 2.5.2 Partida de ejemplo (transcripción real de consola)

La siguiente transcripción se obtuvo ejecutando el programa con la base recién creada. El usuario
piensa en una **foca**; el sistema adivina «delfín», falla, aprende, y en la segunda partida acierta.

```text
============================================================
          ADIVINA EL ANIMAL - IA SIMBOLICA (arbol de decision)
============================================================
Base inicial creada (no habia archivo valido). Se guardara en: data/base_conocimiento.json
Animales en la base: 20 | Preguntas: 19 | Partidas historicas: 0

------------------------------------------------------------
MENU PRINCIPAL
  1. Jugar
  2. Ver estadisticas
  3. Ver base de conocimiento (arbol)
  4. Salir
------------------------------------------------------------
Opcion: 1

Piensa en un animal... (responde s/n)
¿Vive en el agua? (s/n): s
¿Es un mamifero marino? (s/n): s
¿Es mucho mas grande que una persona? (s/n): n

Creo que tu animal es: Delfin
¿He acertado? (s/n): n
He fallado. Vamos a aprender.
¿Que animal pensaste? foca
¿Que pregunta distingue a 'foca' de 'delfin'? Tiene el cuerpo cubierto de pelo y se arrastra en tierra
Para 'foca', la respuesta a "¿Tiene el cuerpo cubierto de pelo y se arrastra en tierra?" es si? (s/n): s

Aprendido: Foca ahora cuelga de "¿Tiene el cuerpo cubierto de pelo y se arrastra en tierra?".
Base actualizada: 21 animales, 20 preguntas, altura 10.
(Base de conocimiento guardada en disco.)

------------------------------------------------------------
MENU PRINCIPAL
  1. Jugar
  2. Ver estadisticas
  3. Ver base de conocimiento (arbol)
  4. Salir
------------------------------------------------------------
Opcion: 1

Piensa en un animal... (responde s/n)
¿Vive en el agua? (s/n): s
¿Es un mamifero marino? (s/n): s
¿Es mucho mas grande que una persona? (s/n): n
¿Tiene el cuerpo cubierto de pelo y se arrastra en tierra? (s/n): s

Creo que tu animal es: Foca
¿He acertado? (s/n): s
¡He ganado! El arbol tiene ahora 21 animales.
Puedes volver a jugar cuando quieras.

------------------------------------------------------------
MENU PRINCIPAL
  1. Jugar
  2. Ver estadisticas
  3. Ver base de conocimiento (arbol)
  4. Salir
------------------------------------------------------------
Opcion: 2

------------------------------------------------------------
ESTADISTICAS
------------------------------------------------------------
  Partidas jugadas........: 2
  Aciertos................: 1
  Fallos..................: 1
  Tasa de acierto.........: 50.0 %
  Media de preguntas......: 3.50 por partida
  Preguntas formuladas....: 7
  Animales aprendidos.....: 1
  Animales en la base.....: 21
  Preguntas en el arbol...: 20
  Altura del arbol........: 10 (ideal 5)
  Profundidad media.......: 5.62
  Equilibrio..............: 0.50  (1.00 = optimo, ~0 = degenerado)
------------------------------------------------------------
```

La rama nueva aparece en el árbol (opción 3):

```text
[P] ¿Vive en el agua?
|-- SI: ¿Es un mamifero marino?
|       |-- SI: ¿Es mucho mas grande que una persona?
|       |       |-- SI: [ballena]
|       |       +-- NO: ¿Tiene el cuerpo cubierto de pelo y se arrastra en tierra?
|       |               |-- SI: [foca]
|       |               +-- NO: [delfin]
|       +-- NO: ¿Es un ave?
|               |-- SI: [pinguino]
...
```

Y el archivo `data/base_conocimiento.json` crece con el nodo nuevo:

```json
{
  "question": "¿Es mucho mas grande que una persona?",
  "yesChild": { "animal": "ballena", "...": "..." },
  "noChild": {
    "question": "¿Tiene el cuerpo cubierto de pelo y se arrastra en tierra?",
    "yesChild": { "animal": "foca", "...": "..." },
    "noChild":  { "animal": "delfin", "...": "..." }
  }
}
```

Transcripción íntegra en `docs/experimento/transcripcion_partida.txt`.

#### 2.5.3 Tabla de métricas

Resultados de `ExperimentReportRunner` con semilla 20261202 (100 partidas en la línea base, 15 por
fase y 30 en el control):

| Etapa | Animales | Preguntas | Repetidas | Altura | Prof. media | Equilibrio | Aciertos | Fallos | Tasa de acierto | Preguntas/partida |
|-------|---------:|----------:|----------:|-------:|------------:|-----------:|---------:|-------:|----------------:|------------------:|
| 0. Base inicial (20 animales) | 20 | 19 | 0 | 10 | 5,65 | 0,50 | 100 | 0 | 100,0 % | 5,65 |
| 1a. Animales nuevos SIN aprender | 20 | 19 | 0 | 10 | 5,65 | 0,50 | 0 | 15 | 0,0 % | 6,80 |
| 1b. Tras aprender 5 (solo nuevos) | 25 | 24 | 2 | 12 | 6,40 | 0,42 | 15 | 0 | 100,0 % | 8,40 |
| 1c. Tras aprender 5 (base completa) | 25 | 24 | 2 | 12 | 6,40 | 0,42 | 75 | 0 | 100,0 % | 6,40 |
| 2a. Animales nuevos SIN aprender | 25 | 24 | 2 | 12 | 6,40 | 0,42 | 0 | 15 | 0,0 % | 6,80 |
| 2b. Tras aprender 10 (solo nuevos) | 30 | 29 | 3 | 12 | 6,83 | 0,42 | 15 | 0 | 100,0 % | 8,20 |
| 2c. Tras aprender 10 (base completa) | 30 | 29 | 3 | 12 | 6,83 | 0,42 | 90 | 0 | 100,0 % | 6,83 |
| 3a. Animales nuevos SIN aprender | 30 | 29 | 3 | 12 | 6,83 | 0,42 | 0 | 15 | 0,0 % | 5,60 |
| 3b. Tras aprender 15 (solo nuevos) | 35 | 34 | 7 | 12 | 6,97 | 0,50 | 15 | 0 | 100,0 % | 7,00 |
| 3c. Tras aprender 15 (base completa) | 35 | 34 | 7 | 12 | 6,97 | 0,50 | 105 | 0 | 100,0 % | 6,97 |
| 4. Control: preguntas ambiguas | 30 | 29 | 9 | 13 | 6,90 | 0,38 | 0 | 30 | 0,0 % | 9,10 |

**Lectura de la tabla**

1. **Aprendizaje efectivo.** La tasa de acierto sobre los animales del lote pasa de **0 %** antes de
   aprenderlos a **100 %** después en las tres fases. El aprendizaje no es cosmético: el sistema
   incorpora exactamente los conceptos que le faltaban.
2. **Coste en preguntas.** Las partidas sobre animales recién aprendidos necesitan más preguntas
   (8,40; 8,20; 7,00) que la media histórica (5,65), porque el nodo nuevo se inserta al final de una
   rama ya profunda. En cambio, la media sobre la base completa crece suavemente: **5,65 → 6,40 →
   6,83 → 6,97**. Es el precio natural de tener más conceptos que distinguir.
3. **Crecimiento de la base.** De 20 a 35 animales (+75 %), de 19 a 34 preguntas (+79 %) y de altura
   10 a 12. El crecimiento es aproximadamente lineal en nodos (1 pregunta + 1 hoja por aprendizaje),
   como predice el modelo formal.
4. **Desequilibrio.** El índice de equilibrio baja de 0,50 a 0,42 en la primera fase: la altura real
   crece más rápido que la ideal \(\lceil \log_2 n \rceil\). Cada inserción añade un nivel sin
   reorganizar el resto, de modo que las ramas viejas se vuelven relativamente más cortas y las
   nuevas más profundas. La subida final a 0,50 en la fase 3 se explica porque los últimos animales
   aprendidos se insertaron en ramas poco profundas, lo que demuestra que la evolución depende del
   orden de presentación.
5. **Preguntas repetidas.** Crecen de 0 a 7 al final del aprendizaje real (porque algunas preguntas
   nuevas, como «¿es un mamífero?», ya existían en otra parte del árbol) y a **9** en el control
   ambiguo, donde el 100 % de las preguntas nuevas son idénticas. La métrica es un indicador directo
   de aprendizaje redundante.
6. **Control negativo.** Con preguntas que no discriminan, los 10 animales aprendidos siguen sin
   poder adivinarse (**0 %**), la altura crece a 13 (la máxima del experimento) y la profundidad
   media es 6,90. El árbol no ha aprendido nada útil, pero ha pagado el coste de crecer.

#### 2.5.4 Discusión: ¿el árbol crece de forma equilibrada o degenera?

**No degenera en lista, pero se desequilibra de forma medible.** La distinción es importante:

- **Peor caso teórico (degeneración total).** Si cada animal nuevo se inserta siempre en la misma
  rama y con una pregunta que solo lo distingue del adivinado, el árbol se convierte en una cadena:
  altura \(O(n)\), profundidad media \(O(n)\), y el juego se vuelve injugable (decenas de preguntas).
  Con 20 animales la cadena tendría altura 19; nuestro árbol tiene altura 10.
- **Comportamiento observado.** La altura crece de 10 a 12 con 15 animales nuevos, mientras la altura
  ideal pasa de 5 a 6. El equilibrio cae de 0,50 a 0,42. Es un **desequilibrio moderado**: el árbol
  crece de forma «descentrada», no catastrófica, porque las preguntas aportadas por el usuario
  resultan razonablemente generales y se insertan en distintas ramas.
- **Factor decisivo: la calidad de la pregunta.** El experimento con preguntas ambiguas demuestra que
  el mismo mecanismo de inserción, con preguntas no discriminantes, produce un árbol un 30 % más alto
  (13 frente a 10) y sin ninguna mejora de acierto. La degeneración no la provoca el algoritmo de
  inserción, sino la falta de información en la pregunta.

**¿Qué pasa si el usuario introduce preguntas ambiguas?**

1. **Preguntas redundantes.** Una pregunta que ya existía en el camino (por ejemplo «¿es un
   mamífero?» aplicada a un mamífero) crea un nodo que no separa nada: el animal nuevo queda en una
   rama que ningún camino coherente alcanza. En el código, `learn` no puede detectarlo (no conoce la
   semántica), y el simulador lo evita solo porque comprueba explícitamente el camino
   (`questionOnPath`). Un usuario humano puede introducir esa contradicción: el sistema la acepta y
   el animal se vuelve **inalcanzable en la práctica**.
2. **Preguntas subjetivas o de respuesta variable.** «¿Es peligroso?» o «¿es grande?» dependen del
   contexto: dos usuarios responderán distinto, y el árbol aprenderá una distinción inestable.
3. **Duplicados semánticos.** «¿Tiene plumas?» y «¿está cubierto de plumas?» son nodos distintos para
   el sistema; el árbol acumula preguntas equivalentes y la profundidad crece sin ganancia
   informativa (la métrica «Repetidas» solo detecta duplicados exactos, por lo que subestima el
   problema real).
4. **Mitigaciones posibles.** (a) Validar que la pregunta no aparezca ya en el camino recorrido;
   (b) normalizar el texto (minúsculas, sin acentos, sin signos) antes de comparar; (c) ofrecer una
   lista cerrada de rasgos (como hace el simulador) y dejar el texto libre solo como opción avanzada;
   (d) permitir editar/borrar nodos desde el menú.

### 2.6 Calendario sugerido

| Fase | Semanas | Actividades | Entregable |
|------|---------|-------------|------------|
| **1. Propuesta** | 1–2 | Definición del problema, modelación formal del árbol, elección del formato de persistencia, diseño de la arquitectura y de la base inicial de 20 animales | Documento de propuesta + diagramas de clases y de flujo |
| **2. Datos** | 3–4 | Codificación de `Node`, `DecisionTree`, `DefaultKnowledge`; carga/guardado en JSON; validación de la base; pruebas unitarias del modelo y de la persistencia | Código del modelo + `data/base_conocimiento.json` + primeros tests |
| **3. Juego y experimento** | 5–6 | Implementación de `Game`, `ConsoleIO`, `Statistics` y `Main`; menú y validaciones; simulador del experimento; ejecución de las fases y recogida de métricas | Juego funcional + `docs/experimento/metricas_experimento.txt` + transcripción |
| **4. Entrega final** | 7–8 | Redacción del informe, revisión bibliográfica, discusión de resultados, revisión de código y de tests, empaquetado (`mvn clean package`) | Memoria en Markdown + JAR ejecutable + repositorio etiquetado |

Hitos de control: revisión de la propuesta al final de la semana 2; demostración del juego al final
de la semana 4; entrega del borrador del informe al final de la semana 6; entrega definitiva en la
semana 8.

---

## 3. Conclusiones y recomendaciones

### 3.1 Qué se aprendió sobre representación del conocimiento

1. **Las estructuras simples capturan conocimiento complejo si la jerarquía es buena.** Un árbol
   binario de 34 nodos internos codifica la distinción entre 35 animales, y cada decisión es
   explicable mostrando el camino de preguntas. La potencia no está en la estructura, sino en la
   calidad de las preguntas.
2. **La inferencia puede ser trivial y aun así útil.** El «motor de inferencia» es un `while` que
   baja por el árbol. La inteligencia del sistema reside en el conocimiento almacenado, no en el
   algoritmo: es la lección central de los sistemas expertos.
3. **El aprendizaje incremental es barato pero local.** Refinar una hoja cuesta \(O(1)\) y conserva
   todo el conocimiento previo, pero no garantiza optimalidad global: el árbol puede desequilibrarse
   y acumular redundancias. Un algoritmo de inducción por ganancia de información (ID3/C4.5)
   construiría árboles más compactos, a costa de reprocesar los datos.
4. **La calidad de la pregunta lo es todo.** El control negativo lo demuestra de forma contundente:
   el mismo mecanismo de inserción con preguntas informativas da 100 % de acierto; con preguntas
   ambiguas da 0 % y un árbol más alto. En representación del conocimiento, la información añadida
   importa más que el número de nodos.
5. **Persistir en texto legible multiplica el valor didáctico.** Poder abrir el JSON y ver cómo
   crece el árbol convierte una caja negra en un objeto de estudio; es también la razón por la que
   se descartó la serialización binaria de Java.

### 3.2 Limitaciones declaradas

- **El sistema no es una IA general.** Es un clasificador determinista sobre un dominio cerrado
  (animales) y un vocabulario cerrado (las preguntas que contiene). No razona sobre propiedades no
  previstas, no comprende el lenguaje y no generaliza a otros dominios sin reconstruir la base.
- **El conocimiento está sesgado por el usuario.** Las preguntas y los animales nuevos los aporta la
  persona; el sistema no verifica su corrección biológica ni su consistencia semántica.
- **El árbol puede degenerar.** Se ha medido un desequilibrio moderado (equilibrio 0,50 → 0,42); con
  preguntas pobres o animales muy similares puede llegar a comportarse como una lista.
- **No hay estimación de incertidumbre.** No se asignan probabilidades: el sistema no puede decir
  «estoy 70 % seguro». Akinator sí lo hace y por eso elige mejor la siguiente pregunta.
- **El experimento usa un oráculo simulado.** Los resultados son reproducibles y comparables, pero
  reflejan el modelo de rasgos del simulador, no el comportamiento de una población real de
  usuarios. Las tasas absolutas de acierto no deben extrapolarse a seres humanos.
- **Una sola sesión, un solo archivo.** No hay concurrencia ni control de versiones del
  conocimiento: dos instancias simultáneas sobrescribirían el archivo.

### 3.3 Recomendaciones y trabajo futuro

1. **Generación automática de preguntas a partir de rasgos.** Sustituir el texto libre por un
   vocabulario de rasgos (como el de `Traits`) permitiría comprobar automáticamente que la pregunta
   propuesta discrimina y no está ya en el camino, eliminando la principal fuente de degeneración.
2. **Reequilibrado periódico.** Reconstruir el árbol con un algoritmo de inducción (ID3 con ganancia
   de información) cuando la altura supere un umbral, conservando las preguntas aprendidas. Se
   mediría la mejora con el mismo simulador.
3. **Modo 2 jugadores.** Un jugador piensa el animal y el otro responde; el sistema arbitra y
   registra quién aporta mejores preguntas.
4. **Preguntas con incertidumbre.** Asignar a cada arco una probabilidad estimada a partir del
   historial de respuestas, acercando el sistema al enfoque de Akinator.
5. **Interfaz gráfica o web.** El modelo está desacoplado de la consola (`ConsoleIO` inyectable), por
   lo que sustituirlo por una UI Swing/JavaFX o un servicio REST no requiere tocar el árbol.
6. **Historial de partidas.** Guardar un registro de partidas para analizar qué preguntas generan más
   fallos y proponer su reformulación.
7. **Exportación del árbol a otros formatos** (DOT/Graphviz, CSV de reglas `SI-ENTONCES`) para
   reutilizar el conocimiento en otros sistemas.

---

## 4. Instrucciones de ejecución

### 4.1 Requisitos

- **JDK 11 o superior** (probado con JDK 20 y compatible con 11 por `maven.compiler.release`).
- **Maven 3.6 o superior.**
- Terminal con codificación UTF-8 recomendada (el programa fuerza UTF-8 en su salida).

Comprobar el entorno:

```bash
java -version      # debe mostrar 11 o superior
mvn -version
```

### 4.2 Compilación y pruebas

```bash
# 1. Compilar y empaquetar (ejecuta también los tests)
mvn clean package

# 2. Solo los tests
mvn test

# 3. Informe de tests en target/surefire-reports/
```

El `pom.xml` usa `maven-shade-plugin`, de modo que el JAR resultante incluye Gson y es ejecutable
directamente (`Main-Class: edu.adivina.animal.Main`).

### 4.3 Ejecución

```bash
# Opción A: JAR ejecutable
java -jar target/adivina-el-animal-1.0.0.jar

# Opción B: con una base de conocimiento alternativa
java -jar target/adivina-el-animal-1.0.0.jar ruta/a/mi_base.json

# Opción C: sin empaquetar (clases + dependencia)
mvn -q dependency:build-classpath -Dmdep.outputFile=cp.txt
java -cp "target/classes:$(cat cp.txt)" edu.adivina.animal.Main

# Opción D: simulador del experimento (tabla de métricas)
java -cp target/classes:$(cat cp.txt) edu.adivina.animal.experiment.ExperimentReportRunner
```

> En Windows, sustituir `:` por `;` en el classpath.

### 4.4 Uso del menú

| Opción | Acción |
|--------|--------|
| `1` | Jugar una partida (responder `s`/`n`; si falla, indicar animal y pregunta) |
| `2` | Ver estadísticas acumuladas y métricas de forma del árbol |
| `3` | Ver el árbol completo en ASCII y la lista de animales |
| `4` | Salir (guarda la base) |

Respuestas válidas en las preguntas: `s`, `si`, `sí`, `n`, `no` (sin distinguir mayúsculas). Cualquier
otra entrada se rechaza y se repite la pregunta. En los menús solo se aceptan números dentro del
rango. `Ctrl+D` (o `Ctrl+Z` en Windows) finaliza la entrada de forma ordenada y guarda la base.

### 4.5 Lista de archivos del proyecto

```
IA_prueba/
├── pom.xml                                   Configuración Maven (Gson, JUnit 5, shade)
├── README.md                                 Guía rápida del repositorio
├── INFORME.md                                Este informe
├── data/
│   └── base_conocimiento.json                Base persistida (20 animales, se amplía al jugar)
├── docs/
│   └── experimento/
│       ├── metricas_experimento.txt          Salida completa del simulador
│       └── transcripcion_partida.txt         Transcripción íntegra de la partida de ejemplo
├── src/main/java/edu/adivina/animal/
│   ├── Main.java                             Menú, ciclo de vida y guardado
│   ├── model/Node.java                       Nodo pregunta/animal
│   ├── model/DecisionTree.java               Recorrido, aprendizaje y métricas
│   ├── logic/Game.java                       Bucle de partida
│   ├── stats/Statistics.java                 Contadores y tasas
│   ├── persistence/KnowledgeBase.java        Carga/guardado JSON atómico
│   ├── persistence/KnowledgeSnapshot.java    DTO raíz del archivo
│   ├── persistence/DefaultKnowledge.java     Base inicial de 20 animales
│   ├── ui/ConsoleIO.java                     E/S validada
│   ├── ui/EndOfInputException.java           Fin de entrada
│   ├── experiment/Traits.java                Vocabulario de rasgos
│   ├── experiment/ExperimentReport.java      Tabla de métricas en Markdown
│   └── experiment/ExperimentReportRunner.java  Simulador del experimento
└── src/test/java/edu/adivina/animal/
    ├── DecisionTreeTest.java                 Recorrido, aprendizaje, métricas
    ├── KnowledgeBaseTest.java                Persistencia y cuarentena
    ├── StatisticsTest.java                   Contadores y tasas
    ├── GameTest.java                         Integración del bucle de juego
    ├── ConsoleIOTest.java                    Validación de entrada
    └── ExperimentTest.java                   Reproducibilidad y coherencia del experimento
```

---

## 5. Cómo probar el aprendizaje paso a paso

El objetivo es **forzar un fallo y comprobar cómo crece el archivo de datos**.

1. **Partir de un estado conocido.** Guarda una copia del archivo y anota su tamaño y el número de
   animales:

   ```bash
   cp data/base_conocimiento.json /tmp/base_antes.json
   wc -c data/base_conocimiento.json
   grep -c '"animal"' data/base_conocimiento.json
   ```

2. **Arrancar el juego** con `java -jar target/adivina-el-animal-1.0.0.jar` y elegir `1. Jugar`.

3. **Pensar en un animal que no esté en la base** (por ejemplo *foca*, *koala*, *camello*, *zorro*,
   *búho*). Responder `s`/`n` con sinceridad. El sistema propondrá un animal parecido y fallará.

4. **Enseñarle el animal** cuando pregunte «¿He acertado?» (`n`), indicar el nombre (`foca`) y una
   pregunta que lo distinga del animal adivinado (por ejemplo
   `Tiene el cuerpo cubierto de pelo y se arrastra en tierra`). Responder `s` si la respuesta correcta
   para el animal nuevo es «sí».

5. **Comprobar el mensaje de aprendizaje**: debe indicar el animal nuevo, la pregunta, y el nuevo
   total (`21 animales, 20 preguntas`). Además verás `(Base de conocimiento guardada en disco.)`.

6. **Verificar el archivo** sin salir del juego (en otra terminal):

   ```bash
   wc -c data/base_conocimiento.json          # ha crecido
   grep -c '"animal"' data/base_conocimiento.json   # 21 (una hoja más)
   python3 -m json.tool data/base_conocimiento.json | grep -A2 foca
   ```

   Aparecerá un nodo interno nuevo cuya pregunta es la introducida y, colgando de él, las hojas
   `"foca"` y el animal que el sistema había adivinado.

7. **Repetir la partida pensando en el mismo animal.** Ahora el sistema formulará la pregunta nueva,
   responderá correctamente y mostrará «¡He ganado!»; en `2. Ver estadísticas` la tasa de acierto
   habrá subido y `Animales aprendidos` valdrá 1.

8. **Probar el caso degenerado.** Volver a fallar y, cuando pida la pregunta, introducir algo ambiguo
   como `Es un animal conocido`. El sistema la acepta, pero el animal nuevo quedará en una rama que
   casi nunca se alcanza: en la siguiente partida no lo adivinará. Es la ilustración práctica de la
   discusión de §2.5.4. Para recuperar la base original basta con copiar `/tmp/base_antes.json` sobre
   `data/base_conocimiento.json`.

9. **Reiniciar desde cero** (opcional): borrar `data/base_conocimiento.json` y arrancar de nuevo; el
   programa detecta la ausencia y regenera la base de 20 animales.

---

## Anexo A. Correspondencia entre entregables y archivos

| Entregable | Dónde está |
|------------|------------|
| 1. `pom.xml` y estructura | `pom.xml`, `src/main/java`, `src/test/java` |
| 2. Código Java completo | `Main`, `Node`, `DecisionTree`, `KnowledgeBase`, `Game`, `Statistics` (+ `ConsoleIO`, `DefaultKnowledge`, `KnowledgeSnapshot`, simulador) |
| 3. Base inicial de 20 animales | `persistence/DefaultKnowledge.java` y `data/base_conocimiento.json` |
| 4. Tests JUnit | `src/test/java/edu/adivina/animal/*.java` (62 pruebas) |
| 5. Informe | `INFORME.md` |
| 6. Instrucciones y lista de archivos | §4 de este informe y `README.md` |
| 7. Calendario | §2.6 de este informe |

## Anexo B. Resultado de la suite de pruebas

```text
[        62 tests found           ]
[        62 tests successful      ]
[         0 tests failed          ]
```

## Anexo C. Reproducibilidad del experimento

- Semilla por defecto: `20261202L` (se puede cambiar: `ExperimentReportRunner 1234`).
- El simulador imprime la tabla en Markdown y un registro por fase; la salida usada en este informe
  está guardada en `docs/experimento/metricas_experimento.txt`.
- `ExperimentTest` verifica que dos ejecuciones con la misma semilla producen tablas idénticas.
