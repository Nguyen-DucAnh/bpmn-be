package com.company.workflow.application;

import java.util.Map;

public interface ExpressionResolver {

    Object resolve(String expression, Map<String, Object> context, Map<String, Object> trigger);

    String resolveTemplate(String template, Map<String, Object> context, Map<String, Object> trigger);
}
