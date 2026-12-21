package io.credora.ai;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

@SpringBootTest
class VectorStoreTest {

    @Autowired
    private VectorStore vectorStore;

    @Test
    void storeDocuments() {

        List<Document> documents = List.of(

                new Document(
                        """
                        Customers with overdue installments
                        cannot apply for a new credit facility
                        until all overdue payments are settled.
                        """,
                        Map.of(
                                "source", "credit-policy.pdf",
                                "category", "CREDIT",
                                "page", 1
                        )
                ),

                new Document(
                        """
                        Customers can charge their wallet
                        using a debit card or bank transfer.
                        """,
                        Map.of(
                                "source", "wallet-guide.pdf",
                                "category", "WALLET",
                                "page", 2
                        )
                ),

                new Document(
                        """
                        Loan installments must be paid monthly
                        according to the repayment schedule.
                        """,
                        Map.of(
                                "source", "loan-policy.pdf",
                                "category", "INSTALLMENT",
                                "page", 3
                        )
                ),

                new Document(
                        """
                        A late payment penalty of 2 percent
                        applies to overdue installments.
                        """,
                        Map.of(
                                "source", "penalty-policy.pdf",
                                "category", "PENALTY",
                                "page", 4
                        )
                ),

                new Document(
                        """
                        Customers can reset their password
                        using their registered mobile number.
                        """,
                        Map.of(
                                "source", "security-guide.pdf",
                                "category", "SECURITY",
                                "page", 5
                        )
                )
        );

        vectorStore.add(documents);
    }

    @Test
    void similaritySearchWithThreshold() {

        SearchRequest request = SearchRequest.builder()
                .query("جریمه دیرکرد قسط چقدر است؟")
                .topK(5)
                .similarityThreshold(0.75)
                .build();

        List<Document> documents =
                vectorStore.similaritySearch(request);

        printResults(documents);
    }

    @Test
    void similaritySearchWithMetadataFilter() {

        SearchRequest request = SearchRequest.builder()
                .query("جریمه دیرکرد قسط چقدر است؟")
                .topK(5)
                .filterExpression("category == 'WALLET'")
                .build();

        List<Document> documents =
                vectorStore.similaritySearch(request);

        printResults(documents);
    }

    @Test
    void multilingualSearch() {

        List<String> queries = List.of(
                "چگونه کیف پولم را شارژ کنم؟",
                "How can I add money to my wallet?",
                "Hur kan jag fylla på min plånbok?"
        );

        for (String query : queries) {

            System.out.println("========================");
            System.out.println("Query: " + query);

            SearchRequest request = SearchRequest.builder()
                    .query(query)
                    .topK(1)
                    .build();

            printResults(vectorStore.similaritySearch(request));
        }
    }

    @Test
    void similaritySearch() {

        SearchRequest request = SearchRequest.builder()
                .query("جریمه دیرکرد قسط چقدر است؟")
                .topK(5)
                .build();

        List<Document> documents =
                vectorStore.similaritySearch(request);

        printResults(documents);
    }

    private void printResults(List<Document> documents) {

        System.out.println("Results: " + documents.size());

        for (Document document : documents) {

            System.out.println("------------------------");
            System.out.println("Score: " + document.getScore());
            System.out.println("Content: " + document.getText());
            System.out.println("Metadata: " + document.getMetadata());
        }
    }
}
