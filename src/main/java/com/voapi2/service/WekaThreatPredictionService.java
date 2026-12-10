
package com.voapi2.service;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import weka.classifiers.trees.RandomForest;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class WekaThreatPredictionService {

    private static final Logger logger =
            LoggerFactory.getLogger(WekaThreatPredictionService.class);

    private static final List<String> METHODS = Arrays.asList(
            "GET", "POST", "PUT", "DELETE", "PATCH",
            "TRACE", "TRACK", "OTHER"
    );

    private static final List<String> THREAT_LABELS = Arrays.asList(
            "NORMAL",
            "JWT_MISUSE",
            "BOLA",
            "SQL_INJECTION",
            "PATH_TRAVERSAL",
            "XSS",
            "EXCESSIVE_REQUEST_RATE"
    );

    private RandomForest randomForest;

    private Instances trainingStructure;

    @PostConstruct
    public void trainModel() {

        try {

            List<String[]> rows = loadCsvData();

            if (rows.size() < 10) {
                throw new IllegalStateException(
                        "Insufficient training records: " + rows.size()
                );
            }

            Set<String> pathValues = new LinkedHashSet<>();

            for (String[] row : rows) {
                pathValues.add(row[1]);
            }

            pathValues.add("OTHER");

            List<String> paths = new ArrayList<>(pathValues);

            ArrayList<Attribute> attributes = new ArrayList<>();

            attributes.add(new Attribute("method", METHODS));
            attributes.add(new Attribute("path", paths));
            attributes.add(new Attribute("status_code"));
            attributes.add(new Attribute("requests_per_minute"));
            attributes.add(new Attribute("has_id_parameter"));
            attributes.add(new Attribute("has_token"));
            attributes.add(new Attribute("attack_label", THREAT_LABELS));

            trainingStructure = new Instances(
                    "VOAPI2ThreatTraining",
                    attributes,
                    rows.size()
            );

            trainingStructure.setClassIndex(
                    trainingStructure.numAttributes() - 1
            );

            for (String[] row : rows) {

                double[] values = new double[7];

                values[0] = nominalIndex(
                        attributes.get(0),
                        row[0].trim().toUpperCase()
                );

                values[1] = nominalIndex(
                        attributes.get(1),
                        row[1].trim()
                );

                values[2] = Double.parseDouble(row[2].trim());

                values[3] = Double.parseDouble(row[3].trim());

                values[4] = Double.parseDouble(row[4].trim());

                values[5] = Double.parseDouble(row[5].trim());

                values[6] = nominalIndex(
                        attributes.get(6),
                        row[6].trim()
                );

                trainingStructure.add(
                        new DenseInstance(1.0, values)
                );
            }

            randomForest = new RandomForest();

            randomForest.setNumIterations(100);

            randomForest.setSeed(42);

            randomForest.buildClassifier(trainingStructure);

            logger.info(
                    "VOAPI2+ Weka Random Forest trained successfully. Training records: {}, Threat categories: {}",
                    trainingStructure.numInstances(),
                    THREAT_LABELS.size()
            );

        } catch (Exception ex) {

            logger.error("Weka model training failed", ex);

            throw new IllegalStateException(
                    "Unable to train VOAPI2+ Weka threat model",
                    ex
            );
        }
    }

    private List<String[]> loadCsvData() throws Exception {

        List<String[]> rows = new ArrayList<>();

        ClassPathResource resource =
                new ClassPathResource("ml/training_data.csv");

        try (
                InputStream input = resource.getInputStream();

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                input,
                                StandardCharsets.UTF_8
                        )
                )
        ) {

            String line;

            boolean headerSkipped = false;

            while ((line = reader.readLine()) != null) {

                line = line.trim();

                // Ignore empty lines, including lines before the header.
                if (line.isEmpty()) {
                    continue;
                }

                String[] columns = line.split(",", -1);

                // Skip the CSV header even if it appears after blank lines.
                if (!headerSkipped) {

                    headerSkipped = true;

                    if (columns[0].trim().equalsIgnoreCase("method")
                            || (columns.length == 7
                            && columns[6].trim().equalsIgnoreCase("attack_label"))) {
                        continue;
                    }

                    throw new IllegalStateException(
                            "CSV header is missing or invalid: " + line
                    );
                }

                if (columns.length != 7) {

                    throw new IllegalStateException(
                            "Invalid CSV row: " + line
                    );
                }

                for (int i = 0; i < columns.length; i++) {
                    columns[i] = columns[i].trim();
                }

                if (!THREAT_LABELS.contains(columns[6])) {

                    throw new IllegalStateException(
                            "Unknown threat label: " + columns[6]
                    );
                }

                rows.add(columns);
            }
        }

        if (rows.isEmpty()) {
            throw new IllegalStateException(
                    "No training records found in training_data.csv"
            );
        }

        logger.info(
                "Loaded {} training records from CSV",
                rows.size()
        );

        return rows;
    }

    private double nominalIndex(
            Attribute attribute,
            String value) {

        int index = attribute.indexOfValue(value);

        if (index < 0) {

            index = attribute.indexOfValue("OTHER");
        }

        if (index < 0) {

            throw new IllegalArgumentException(
                    "Unknown nominal value: " + value
            );
        }

        return index;
    }

    public String predict(
            String method,
            String path,
            int statusCode,
            int requestsPerMinute,
            boolean hasIdParameter,
            boolean hasToken) {

        if (randomForest == null || trainingStructure == null) {

            throw new IllegalStateException(
                    "Weka model is not trained"
            );
        }

        try {

            Instance instance = new DenseInstance(
                    trainingStructure.numAttributes()
            );

            instance.setDataset(trainingStructure);

            String normalizedMethod = method == null
                    ? "GET"
                    : method.toUpperCase();

            if (!METHODS.contains(normalizedMethod)) {
                normalizedMethod = "OTHER";
            }

            instance.setValue(
                    trainingStructure.attribute("method"),
                    normalizedMethod
            );

            String normalizedPath = path == null
                    ? "/"
                    : path;

            Attribute pathAttribute =
                    trainingStructure.attribute("path");

            if (pathAttribute.indexOfValue(normalizedPath) < 0) {
                normalizedPath = "OTHER";
            }

            instance.setValue(
                    pathAttribute,
                    normalizedPath
            );

            instance.setValue(
                    trainingStructure.attribute("status_code"),
                    statusCode
            );

            instance.setValue(
                    trainingStructure.attribute("requests_per_minute"),
                    requestsPerMinute
            );

            instance.setValue(
                    trainingStructure.attribute("has_id_parameter"),
                    hasIdParameter ? 1 : 0
            );

            instance.setValue(
                    trainingStructure.attribute("has_token"),
                    hasToken ? 1 : 0
            );

            instance.setClassMissing();

            double prediction =
                    randomForest.classifyInstance(instance);

            if (Double.isNaN(prediction)) {

                return "ML_UNAVAILABLE";
            }

            return trainingStructure.classAttribute().value(
                    (int) prediction
            );

        } catch (Exception ex) {

            logger.error("Weka prediction failed", ex);

            return "ML_UNAVAILABLE";
        }
    }
}
