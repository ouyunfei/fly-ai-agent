package com.fly.flyagent.common;

import lombok.Data;

@Data
public class AgentResponse {
    private String type;
    private int step;
    private String content;
    private boolean done;
    
    public static AgentResponse progress(int step) {
        AgentResponse response = new AgentResponse();
        response.type = "progress";
        response.step = step;
        response.done = false;
        return response;
    }
    
    public static AgentResponse result(String content) {
        AgentResponse response = new AgentResponse();
        response.type = "result";
        response.content = content;
        response.done = true;
        return response;
    }
    
    public static AgentResponse error(String message) {
        AgentResponse response = new AgentResponse();
        response.type = "error";
        response.content = message;
        response.done = true;
        return response;
    }
}