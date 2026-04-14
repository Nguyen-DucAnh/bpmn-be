package com.company.workflow.infrastructure;

import com.company.workflow.application.ScriptValidator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class JsonSchemaScriptValidator implements ScriptValidator {

    private static final String TASK_SCRIPT_SCHEMA = """
            {
              "$schema": "https://json-schema.org/draft/2020-12/schema",
              "type": "object",
              "required": ["language", "entrypoint"],
              "properties": {
                "language": {"type": "string", "minLength": 1},
                "entrypoint": {"type": "string", "minLength": 1},
                "arguments": {"type": "object"},
                "apiConfig": {
                  "type": "object",
                  "required": ["method", "url"],
                  "properties": {
                    "method": {"type": "string", "enum": ["GET", "POST"]},
                    "url": {"type": "string", "minLength": 1},
                    "headers": {"type": "object", "additionalProperties": {"type": "string"}},
                    "connectTimeoutMs": {"type": "integer", "minimum": 0},
                    "readTimeoutMs": {"type": "integer", "minimum": 0}
                  },
                  "additionalProperties": true
                },
                "outputConfig": {
                  "type": "object",
                  "properties": {
                    "targetPath": {"type": "string"},
                    "format": {"type": "string"},
                    "jsonPath": {"type": "string"},
                    "mergeWithContext": {"type": "boolean"}
                  },
                  "additionalProperties": true
                },
                "errorHandlingConfig": {
                  "type": "object",
                  "properties": {
                    "strategy": {"type": "string"},
                    "maxRetries": {"type": "integer", "minimum": 0},
                    "retryDelayMs": {"type": "integer", "minimum": 0},
                    "continueOnError": {"type": "boolean"}
                  },
                  "additionalProperties": true
                }
              },
              "additionalProperties": true
            }
            """;

    private final ObjectMapper objectMapper;
    private final JsonSchema schema;

    public JsonSchemaScriptValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.schema = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012)
                .getSchema(TASK_SCRIPT_SCHEMA);
    }

    @Override
    public void validate(Map<String, Object> scriptJson) {
        JsonNode node = objectMapper.valueToTree(scriptJson);
        Set<ValidationMessage> errors = schema.validate(node);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(errors.stream()
                    .map(ValidationMessage::getMessage)
                    .sorted()
                    .collect(Collectors.joining("; ")));
        }
    }
}
