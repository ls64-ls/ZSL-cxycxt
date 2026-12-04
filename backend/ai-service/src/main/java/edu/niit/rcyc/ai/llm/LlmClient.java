package edu.niit.rcyc.ai.llm;

public interface LlmClient {

    String provider();

    ExtractionPayload extract(String jobDescription);

    String modelName();
}
