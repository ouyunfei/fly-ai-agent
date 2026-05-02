package com.fly.flyagent.rag;

import jakarta.annotation.Resource;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.springframework.ai.vectorstore.pgvector.PgVectorStore.PgDistanceType.COSINE_DISTANCE;
import static org.springframework.ai.vectorstore.pgvector.PgVectorStore.PgIndexType.HNSW;

@Configuration
public class PgVectorVectorStoreConfig {

    @Resource
    private LoveAppDocumentLoader loveAppDocumentLoader;

    /**
     * 临时降级方案：原阿里云 RDS PgVector 实例不可用（欠费/未启动）。
     * 改为内存版 SimpleVectorStore 占位 —— 该 Bean 在 LoveApp 中虽 @Resource 注入但未实际使用
     * （所有相关 advisor 调用均已注释），因此空 SimpleVectorStore 完全满足启动需求。
     * 未来 RDS 恢复后：注释下方 SimpleVectorStore Bean，恢复下方注释中的 PgVector Bean 即可。
     */
    @Bean
    public VectorStore pgVectorVectorStore(EmbeddingModel dashscopeEmbeddingModel) {
        return SimpleVectorStore.builder(dashscopeEmbeddingModel).build();
    }

//    @Bean
//    public VectorStore pgVectorVectorStore(JdbcTemplate jdbcTemplate, EmbeddingModel dashscopeEmbeddingModel) {
//        VectorStore vectorStore = PgVectorStore.builder(jdbcTemplate, dashscopeEmbeddingModel)
//                .dimensions(1536)                    // Optional: defaults to model dimensions or 1536
//                .distanceType(COSINE_DISTANCE)       // Optional: defaults to COSINE_DISTANCE
//                .indexType(HNSW)                     // Optional: defaults to HNSW
//                .initializeSchema(true)              // Optional: defaults to false
//                .schemaName("public")                // Optional: defaults to "public"
//                .vectorTableName("vector_store")     // Optional: defaults to "vector_store"
//                .maxDocumentBatchSize(10000)         // Optional: defaults to 10000
//                .build();
//         //加载文档
//        List<Document> documents = loveAppDocumentLoader.loadMarkdowns();
//        vectorStore.add(documents);
//        return vectorStore;
//
////        // 加载文档，分批添加（DashScope Embedding API 限制单次 batch size 不超过 10）
////        List<Document> documents = loveAppDocumentLoader.loadMarkdowns();
////        int batchSize = 10;
////        for (int i = 0; i < documents.size(); i += batchSize) {
////            int end = Math.min(i + batchSize, documents.size());
////            vectorStore.add(documents.subList(i, end));
////        }
////        return vectorStore;
//    }


}