package com.turganaliev.learning_management;

import com.turganaliev.learning_management.repository.SectionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedData(SectionRepository sectionRepository) {
        return args -> {
            sectionRepository.findById(1L).ifPresent(s -> {
                if (s.getTitle() != null) return;
                s.setTitle("Variables and Data Types");
                s.setContent("""
                        # Variables and Data Types

                        A **variable** is a named container for a value.

                        ```java
                        int count = 10;
                        String name = "Izat";
                        ```

                        ## Primitive types

                        | Type | Size | Example |
                        |---|---|---|
                        | `int` | 32 bit | `42` |
                        | `long` | 64 bit | `42L` |
                        | `double` | 64 bit | `3.14` |
                        | `boolean` | 1 bit | `true` |

                        Primitives hold the value itself. Reference types such as
                        `String` hold a pointer to an object on the heap.
                        """);
                sectionRepository.save(s);
            });

            sectionRepository.findById(2L).ifPresent(s -> {
                if (s.getTitle() != null) return;
                s.setTitle("Control Flow");
                s.setContent("""
                        # Control Flow
    
                        ## Conditionals
    
                        ```java
                        if (score >= 90) {
                            grade = "A";
                        } else if (score >= 80) {
                            grade = "B";
                        }
                        ```
    
                        ## Loops
    
                        - `for` - when the number of iterations is known
                        - `while` - when it depends on a condition
                        - `do while` - runs the body at least once
    
                        Use `break` to leave a loop early and `continue` to skip
                        to the next iteration.
                        """);
                sectionRepository.save(s);
            });
        };
    }
}