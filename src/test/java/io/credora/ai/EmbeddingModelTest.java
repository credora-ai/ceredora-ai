package io.credora.ai;

import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class EmbeddingModelTest {

    @Autowired
    private EmbeddingModel embeddingModel;

    @Test
    void singleEmbedding() {

        String text = "جریمه دیرکرد قسط چقدر است؟";

        long start = System.nanoTime();

        float[] vector = embeddingModel.embed(text);

        long duration = System.nanoTime() - start;

        System.out.println("Dimensions: " + vector.length);

        System.out.println("Duration: "
                + duration / 1_000_000.0 + " ms");

        System.out.println("First 10 dimensions: "
                + Arrays.toString(Arrays.copyOf(vector, 10)));

        assertEquals(768, vector.length);
    }

    @Test
    void batchEmbedding() {

        List<String> texts = List.of(
                "جریمه دیرکرد قسط چقدر است؟",
                "اگر پرداخت اقساطم به تاخیر بیفتد چه میشود؟",
                "How can I charge my wallet?",
                "Hur kan jag betala mitt lån?"
        );

        long start = System.nanoTime();

        List<float[]> vectors = embeddingModel.embed(texts);

        long duration = System.nanoTime() - start;

        System.out.println("Vectors: " + vectors.size());

        System.out.println("Duration: "
                + duration / 1_000_000.0 + " ms");

        for (int i = 0; i < vectors.size(); i++) {

            float[] vector = vectors.get(i);

            System.out.println("Text: " + texts.get(i));
            System.out.println("Dimensions: " + vector.length);

            assertEquals(768, vector.length);
        }

        assertEquals(texts.size(), vectors.size());
    }

    @Test
    void compareSimilarityMetrics() {

        List<String> texts = List.of(
                "جریمه دیرکرد قسط چقدر است؟",
                "اگر پرداخت اقساطم به تاخیر بیفتد چه میشود؟",
                "How much is the late payment penalty?",
                "چگونه کیف پولم را شارژ کنم؟",
                "امروز هوا آفتابی است",
                "یمنتسب سیمنبپسی بمسینب سی",
                "یمsdfنتسب سیمنdsبپسsdsdfی بمsdfسینب سsdfی"
        );

        List<float[]> vectors = embeddingModel.embed(texts);

        float[] query = vectors.getFirst();

        System.out.println("Query: " + texts.getFirst());
        System.out.println("Magnitude: " + magnitude(query));

        for (int i = 0; i < vectors.size(); i++) {

            float[] vector = vectors.get(i);

            System.out.println("---------------------------");
            System.out.println("Text: " + texts.get(i));

            System.out.printf("Magnitude: %.6f%n",
                    magnitude(vector));

            System.out.printf("Cosine: %.6f%n",
                    cosineSimilarity(query, vector));

            System.out.printf("Dot Product: %.6f%n",
                    dotProduct(query, vector));

            System.out.printf("Euclidean: %.6f%n",
                    euclideanDistance(query, vector));

            assertEquals(1.0, magnitude(vector), 0.0001);
        }
    }

    private double dotProduct(float[] a, float[] b) {
        double sum = 0;

        for (int i = 0; i < a.length; i++) {
            sum += (double) a[i] * b[i];
        }

        return sum;
    }

    private double magnitude(float[] vector) {
        return Math.sqrt(dotProduct(vector, vector));
    }

    private double cosineSimilarity(float[] a, float[] b) {
        return dotProduct(a, b)
                / (magnitude(a) * magnitude(b));
    }

    private double euclideanDistance(float[] a, float[] b) {
        double sum = 0;

        for (int i = 0; i < a.length; i++) {
            double difference = (double) a[i] - b[i];
            sum += difference * difference;
        }

        return Math.sqrt(sum);
    }

}