package edu.adivina.animal.persistence;

import com.google.gson.annotations.SerializedName;
import edu.adivina.animal.model.DecisionTree;
import edu.adivina.animal.stats.Statistics;

/**
 * Contenedor raiz del archivo de persistencia (formato JSON).
 *
 * <p>Se separa de {@link DecisionTree} para poder versionar el formato y anadir metadatos
 * (fecha, version) sin tocar el modelo del arbol.</p>
 */
public class KnowledgeSnapshot {

    /** Version del formato del archivo; permite migraciones futuras. */
    @SerializedName("formato")
    private String formatVersion = "1.0";

    /** Marca temporal de la ultima escritura (ISO-8601). */
    @SerializedName("guardado")
    private String savedAt;

    /** Arbol de decision completo. */
    @SerializedName("arbol")
    private DecisionTree tree;

    /** Estadisticas acumuladas. */
    @SerializedName("estadisticas")
    private Statistics statistics;

    public KnowledgeSnapshot() {
    }

    public KnowledgeSnapshot(DecisionTree tree, Statistics statistics, String savedAt) {
        this.tree = tree;
        this.statistics = statistics;
        this.savedAt = savedAt;
    }

    public String getFormatVersion() {
        return formatVersion;
    }

    public void setFormatVersion(String formatVersion) {
        this.formatVersion = formatVersion;
    }

    public String getSavedAt() {
        return savedAt;
    }

    public void setSavedAt(String savedAt) {
        this.savedAt = savedAt;
    }

    public DecisionTree getTree() {
        return tree;
    }

    public void setTree(DecisionTree tree) {
        this.tree = tree;
    }

    public Statistics getStatistics() {
        return statistics;
    }

    public void setStatistics(Statistics statistics) {
        this.statistics = statistics;
    }
}
