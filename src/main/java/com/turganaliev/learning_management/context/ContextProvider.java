package com.turganaliev.learning_management.context;

import com.turganaliev.learning_management.model.ContextType;
import com.turganaliev.learning_management.model.User;

public interface ContextProvider {
    ContextType getType();
    String buildContext(User user, Long targetId);
}
