package com.company.workflow.application;

import com.company.workflow.domain.TaskScript;
import java.util.Map;

public interface ApiCallerService {

    Object call(TaskScript taskScript, Map<String, Object> context, Map<String, Object> trigger);
}
