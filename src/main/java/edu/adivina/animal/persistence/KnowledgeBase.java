package edu.adivina.animal.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import edu.adivina.animal.model.DecisionTree;
import edu.adivina.animal.stats.Statistics;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Acceso al archivo de persistencia de la base de conocimiento.
 *
 * <p>Formato elegido: <b>JSON</b> (Gson 2.10.1). Justificacion frente a la serializacion nativa de
 * Java:</p>
 * <ol>
 *   <li>Es legible e inspeccionable: el usuario puede ver como crece el arbol con un editor de texto
 *       y los diffs de Git son comprensibles.</li>
 *   <li>Es estable ante refactorizaciones (cambiar el paquete de una clase no invalida el archivo,
 *       cosa que si ocurre con {@code ObjectOutputStream} y su nombre de clase serializado).</li>
 *   <li>No tiene problemas de {@code serialVersionUID} ni de clases incompatibles entre versiones
 *       de la JVM.</li>
 *   <li>Permite editar la base a mano para experimentar (por ejemplo, anadir animales masivamente).</li>
 * </ol>
 *
 * <p>La escritura es atomica: se escribe en un archivo temporal y se mueve sobre el definitivo, de
 * modo que un corte de energia no deja el archivo truncado.</p>
 */
public class KnowledgeBase {

    /** Ruta por defecto del archivo de datos (relativa al directorio de ejecucion). */
    public static final String DEFAULT_PATH = "data/base_conocimiento.json";

    private final Path path;
    private final Gson gson;

    private DecisionTree tree;
    private Statistics statistics;

    /** Crea una base de conocimiento apuntando a la ruta por defecto. */
    public KnowledgeBase() {
        this(Paths.get(DEFAULT_PATH));
    }

    /**
     * @param path ruta del archivo JSON de persistencia
     */
    public KnowledgeBase(Path path) {
        this.path = path;
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .serializeNulls()
                .disableHtmlEscaping()
                .create();
        this.statistics = new Statistics();
    }

    /**
     * Carga el archivo; si no existe o esta corrupto, crea la base inicial por defecto.
     *
     * @return {@code true} si se cargo desde disco, {@code false} si se genero la base por defecto
     */
    public boolean load() {
        if (!Files.exists(path)) {
            bootstrap();
            return false;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            KnowledgeSnapshot snapshot = gson.fromJson(reader, KnowledgeSnapshot.class);
            if (snapshot == null || snapshot.getTree() == null || snapshot.getTree().getRoot() == null) {
                bootstrap();
                return false;
            }
            DecisionTree loaded = snapshot.getTree();
            List<String> problems = loaded.validate();
            if (!problems.isEmpty()) {
                // Se conserva el archivo corrupto para inspeccion y se regenera la base.
                quarantine();
                bootstrap();
                return false;
            }
            loaded.reindex();
            this.tree = loaded;
            this.statistics = snapshot.getStatistics() == null ? new Statistics() : snapshot.getStatistics();
            return true;
        } catch (IOException | JsonSyntaxException | IllegalStateException e) {
            quarantine();
            bootstrap();
            return false;
        }
    }

    /**
     * Guarda arbol y estadisticas en disco (creando los directorios necesarios).
     *
     * @throws IOException si no se puede escribir
     */
    public void save() throws IOException {
        save(path);
    }

    /**
     * Guarda arbol y estadisticas en una ruta explicita.
     *
     * @param target ruta destino
     * @throws IOException si no se puede escribir
     */
    public void save(Path target) throws IOException {
        Path parent = target.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        KnowledgeSnapshot snapshot = new KnowledgeSnapshot(tree, statistics, now());
        Path temp = Files.createTempFile(parent == null ? Paths.get(".") : parent, "kb-", ".tmp");
        try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
            gson.toJson(snapshot, writer);
        }
        try {
            // createTempFile crea el archivo con permisos 600; se amplian a 644 para que el JSON
            // generado sea legible incluso si se versiona en un repositorio compartido.
            Files.setPosixFilePermissions(temp, PosixFilePermissions.fromString("rw-r--r--"));
        } catch (UnsupportedOperationException ignored) {
            // Sistemas de archivos sin POSIX (p. ej. Windows): permisos por defecto.
        }
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
    }

    // ------------------------------------------------------------------
    // Gestion de la base
    // ------------------------------------------------------------------

    /** Genera la base inicial por defecto y reinicia estadisticas. */
    public void bootstrap() {
        this.tree = DefaultKnowledge.buildTree();
        this.statistics = new Statistics();
    }

    /** Renombra un archivo ilegible para no perderlo al regenerar la base. */
    private void quarantine() {
        try {
            if (Files.exists(path)) {
                Path broken = Paths.get(path.toString() + ".corrupto-" + System.currentTimeMillis());
                Files.move(path, broken, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) {
            // Si no se puede mover, se sobrescribira al guardar; no es un error fatal.
        }
    }

    private static String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }

    // ------------------------------------------------------------------
    // Accesores
    // ------------------------------------------------------------------

    public Path getPath() {
        return path;
    }

    public DecisionTree getTree() {
        if (tree == null) {
            bootstrap();
        }
        return tree;
    }

    public void setTree(DecisionTree tree) {
        this.tree = tree;
    }

    public Statistics getStatistics() {
        if (statistics == null) {
            statistics = new Statistics();
        }
        return statistics;
    }

    public void setStatistics(Statistics statistics) {
        this.statistics = statistics;
    }

    /** @return JSON del estado actual (util para depurar y para los tests). */
    public String toJson() {
        return gson.toJson(new KnowledgeSnapshot(getTree(), getStatistics(), now()));
    }

    /** Reemplaza el estado a partir de un JSON. */
    public void fromJson(String json) {
        KnowledgeSnapshot snapshot = gson.fromJson(json, KnowledgeSnapshot.class);
        if (snapshot == null || snapshot.getTree() == null || snapshot.getTree().getRoot() == null) {
            throw new IllegalArgumentException("JSON sin arbol valido");
        }
        snapshot.getTree().reindex();
        this.tree = snapshot.getTree();
        this.statistics = snapshot.getStatistics() == null ? new Statistics() : snapshot.getStatistics();
    }
}
