package com.turganaliev.learning_management;

import com.turganaliev.learning_management.model.Course;
import com.turganaliev.learning_management.model.Role;
import com.turganaliev.learning_management.model.Section;
import com.turganaliev.learning_management.model.User;
import com.turganaliev.learning_management.repository.CourseRepository;
import com.turganaliev.learning_management.repository.SectionRepository;
import com.turganaliev.learning_management.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Puts enough course material in the database to develop and demo against.
 *
 * <p>Everything here is matched by title, so running it against a database that
 * already holds some of this content adds only what is missing and never
 * overwrites what a teacher has since edited.</p>
 *
 * <p>This is a bean of its own rather than a lambda inside a configuration class
 * so that {@code @Transactional} actually applies: a lazy relation such as a
 * user's enrolments can only be read inside an open persistence context.</p>
 */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    /** Published on the sign-in page; see ensureDemoUser for why that is deliberate. */
    private static final String DEMO_PASSWORD = "learnix123";

    private final CourseRepository courseRepository;
    private final SectionRepository sectionRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {

        Course java = ensureCourse(courseRepository,
                "Java Fundamentals",
                "Learn core Java concepts from scratch");

        Course spring = ensureCourse(courseRepository,
                "Spring Boot Basics",
                "Build REST APIs with Spring Boot");

        int added = 0;
        added += ensureSection(sectionRepository, java, 1, "Variables and Data Types", VARIABLES);
        added += ensureSection(sectionRepository, java, 2, "Control Flow", CONTROL_FLOW);
        added += ensureSection(sectionRepository, java, 3, "Methods", METHODS);
        added += ensureSection(sectionRepository, java, 4, "Classes and Objects", CLASSES);
        added += ensureSection(sectionRepository, java, 5, "Inheritance and Polymorphism", INHERITANCE);
        added += ensureSection(sectionRepository, java, 6, "Collections", COLLECTIONS);
        added += ensureSection(sectionRepository, java, 7, "Exceptions", EXCEPTIONS);
        added += ensureSection(sectionRepository, java, 8, "Streams and Lambdas", STREAMS);

        added += ensureSection(sectionRepository, spring, 1, "What Spring Boot Gives You", SPRING_INTRO);
        added += ensureSection(sectionRepository, spring, 2, "Dependency Injection", SPRING_DI);
        added += ensureSection(sectionRepository, spring, 3, "Building a REST Controller", SPRING_REST);
        added += ensureSection(sectionRepository, spring, 4, "Persistence with Spring Data JPA", SPRING_JPA);
        added += ensureSection(sectionRepository, spring, 5, "Validation and Error Handling", SPRING_VALIDATION);
        added += ensureSection(sectionRepository, spring, 6, "Securing an API", SPRING_SECURITY);

        log.info("Seeding finished: {} new section(s) written", added);

        ensureDemoUser("demo.student", "Demo", "Student", Role.STUDENT);
        ensureDemoUser("demo.teacher", "Demo", "Teacher", Role.TEACHER);

        enrolNewcomers(userRepository, List.of(java, spring));
    }

    /**
     * Two accounts anyone can sign in to without registering, so the live demo
     * can be opened and used in one click.
     *
     * <p>Their password is public by design. That is fine for a demo, and the
     * teacher account can only reach course material — the seeding above is
     * matched by title, so anything deleted here comes back on the next start.</p>
     */
    private void ensureDemoUser(String username, String firstName, String lastName, Role role) {
        if (userRepository.findByUsername(username).isPresent()) {
            return;
        }

        User user = new User();
        user.setUsername(username);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(username + "@learnix.demo");
        user.setPasswordHash(passwordEncoder.encode(DEMO_PASSWORD));
        user.setRole(role);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);
        log.info("Seeded demo account '{}' with role {}", username, role);
    }

    private Course ensureCourse(CourseRepository courseRepository, String title, String description) {
        return courseRepository.findByTitle(title).orElseGet(() -> {
            Course course = new Course();
            course.setTitle(title);
            course.setDescription(description);
            Course saved = courseRepository.save(course);
            log.info("Seeded course '{}' (id {})", title, saved.getId());
            return saved;
        });
    }

    private int ensureSection(SectionRepository sectionRepository,
                              Course course,
                              int orderIndex,
                              String title,
                              String content) {

        if (sectionRepository.findByCourseAndTitle(course, title).isPresent()) {
            return 0;
        }

        Section section = new Section();
        section.setCourse(course);
        section.setOrderIndex(orderIndex);
        section.setTitle(title);
        section.setContent(content);
        sectionRepository.save(section);
        return 1;
    }

    /**
     * Signs up anyone who is not yet enrolled anywhere, so a freshly registered
     * account has something to read and the home-page assistant has something
     * to talk about.
     */
    private void enrolNewcomers(UserRepository userRepository, List<Course> courses) {
        int enrolled = 0;

        for (User user : userRepository.findAll()) {
            if (user.getEnrolledCourses() != null && !user.getEnrolledCourses().isEmpty()) {
                continue;
            }
            user.setEnrolledCourses(new ArrayList<>(courses));
            userRepository.save(user);
            enrolled++;
        }

        if (enrolled > 0) {
            log.info("Enrolled {} user(s) with no courses into the seeded courses", enrolled);
        }
    }

    // ------------------------------------------------------------ Java course

    private static final String VARIABLES = """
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
            """;

    private static final String CONTROL_FLOW = """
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
            """;

    private static final String METHODS = """
            # Methods

            A method is a named block of code that takes parameters and may
            return a value.

            ```java
            public int add(int a, int b) {
                return a + b;
            }
            ```

            Reading the signature left to right: `public` is who may call it,
            `int` is what comes back, `add` is its name, and the brackets hold
            what it needs.

            ## Overloading

            Two methods may share a name as long as their parameters differ.

            ```java
            public int add(int a, int b) { return a + b; }
            public double add(double a, double b) { return a + b; }
            ```

            The compiler picks which one to call from the argument types. This
            is decided while compiling, not while running.

            ## Arguments are copied

            Java always passes a **copy** of the argument. For a primitive that
            is a copy of the value; for an object it is a copy of the reference.
            So a method can change the fields of an object you passed in, but it
            cannot make your variable point at a different object.
            """;

    private static final String CLASSES = """
            # Classes and Objects

            A class describes what something knows and what it can do. An object
            is one concrete instance of that description.

            ```java
            public class Student {
                private final String name;
                private int grade;

                public Student(String name, int grade) {
                    this.name = name;
                    this.grade = grade;
                }

                public String getName() {
                    return name;
                }
            }
            ```

            ## Encapsulation

            Fields are `private` and reached through methods. The point is not
            secrecy: it is that the class keeps control of its own state, so it
            can validate changes and later change how it stores things without
            breaking every caller.

            ## Constructors

            A constructor runs once, when the object is created, and its job is
            to leave the object in a valid state. If you write none, Java gives
            you an empty one for free.
            """;

    private static final String INHERITANCE = """
            # Inheritance and Polymorphism

            ## Inheritance

            A class can extend another and gain its fields and methods.

            ```java
            public class Teacher extends Person {
                private String subject;
            }
            ```

            Reach for it when the child genuinely **is a** kind of the parent.
            If you only want to reuse some code, holding an instance as a field
            usually ages better than extending.

            ## Polymorphism

            One reference type, many runtime behaviours.

            ```java
            List<String> names = new ArrayList<>();
            ```

            The variable is declared as `List`, so the rest of the code only
            depends on what a list can do. Swapping in a `LinkedList` changes
            nothing else.

            ## Abstract classes and interfaces

            | | Abstract class | Interface |
            |---|---|---|
            | State | can hold fields | constants only |
            | How many | extend one | implement many |
            | Use for | shared partial implementation | a capability or contract |
            """;

    private static final String COLLECTIONS = """
            # Collections

            The collections framework covers the data structures you reach for
            daily.

            | Interface | Common implementation | Good at |
            |---|---|---|
            | `List` | `ArrayList` | ordered access by index |
            | `Set` | `HashSet` | membership, no duplicates |
            | `Map` | `HashMap` | lookup by key |
            | `Queue` | `ArrayDeque` | adding and removing at the ends |

            ```java
            Map<String, Integer> scores = new HashMap<>();
            scores.put("izat", 95);

            int score = scores.getOrDefault("izat", 0);
            ```

            ## Choosing one

            - Looking things up by a key: `HashMap`
            - Keeping order and reading by position: `ArrayList`
            - Removing duplicates: `HashSet`

            `ArrayList` reads by index in constant time but shifts elements when
            you remove from the middle. `HashMap` gives constant-time lookup on
            average, provided keys implement `hashCode` and `equals` sensibly.
            """;

    private static final String EXCEPTIONS = """
            # Exceptions

            An exception is how a method reports that it could not do what its
            name promises.

            ```java
            try {
                int result = divide(10, 0);
            } catch (ArithmeticException e) {
                System.out.println("Cannot divide by zero");
            } finally {
                System.out.println("Always runs");
            }
            ```

            ## Checked and unchecked

            - **Checked** (`IOException`): the compiler forces you to handle or
              declare it. For conditions a caller can reasonably recover from.
            - **Unchecked** (`IllegalArgumentException`, `NullPointerException`):
              usually a bug. Fix the code rather than catching it.

            ## Rules of thumb

            Catch an exception only where you can actually do something about
            it. An empty `catch` block hides a problem instead of solving one,
            and makes the eventual failure much harder to trace.
            """;

    private static final String STREAMS = """
            # Streams and Lambdas

            ## Lambdas

            A lambda is a short way of writing a function you pass as a value.

            ```java
            names.forEach(name -> System.out.println(name));
            ```

            ## Streams

            A stream is a pipeline over a collection: filter it, transform it,
            then collect the result.

            ```java
            List<String> topStudents = students.stream()
                    .filter(student -> student.getGrade() > 90)
                    .map(Student::getName)
                    .sorted()
                    .toList();
            ```

            Each step returns a new stream and nothing actually runs until the
            final operation — `toList`, `collect`, `count` — asks for a result.

            ## When not to use them

            A plain loop is clearer for anything that mutates state or breaks
            out early. Streams shine when you are describing a transformation.
            """;

    // ---------------------------------------------------------- Spring course

    private static final String SPRING_INTRO = """
            # What Spring Boot Gives You

            Spring Boot is Spring with the setup already done.

            - **Auto-configuration** wires components based on what is on the
              classpath. Add the web starter and you get an HTTP server.
            - **Starters** are dependency bundles: `spring-boot-starter-web`
              pulls in Spring MVC, Jackson and an embedded Tomcat at versions
              known to work together.
            - **Embedded server** means the application is a plain jar you run,
              not a war you deploy into something else.

            ```java
            @SpringBootApplication
            public class Application {
                public static void main(String[] args) {
                    SpringApplication.run(Application.class, args);
                }
            }
            ```

            `@SpringBootApplication` is three annotations in one: component
            scanning, auto-configuration, and marking this class as a source of
            bean definitions.
            """;

    private static final String SPRING_DI = """
            # Dependency Injection

            A class states what it needs; the framework supplies it.

            ```java
            @Service
            public class CourseService {

                private final CourseRepository courseRepository;

                public CourseService(CourseRepository courseRepository) {
                    this.courseRepository = courseRepository;
                }
            }
            ```

            Spring sees the constructor, finds a `CourseRepository` bean and
            passes it in.

            ## Why constructor injection

            - The field can be `final`, so the dependency cannot change later
            - The object is never half-built
            - A test can pass a mock in directly, with no framework involved

            Field injection with `@Autowired` looks shorter but gives up all
            three.

            ## The stereotypes

            `@Component` is the general one. `@Service`, `@Repository` and
            `@Controller` are the same thing with intent attached — and
            `@Repository` additionally translates database exceptions.
            """;

    private static final String SPRING_REST = """
            # Building a REST Controller

            ```java
            @RestController
            @RequestMapping("/api/courses")
            public class CourseController {

                private final CourseService courseService;

                @GetMapping("/{id}")
                public ResponseEntity<CourseDto> one(@PathVariable Long id) {
                    return ResponseEntity.ok(courseService.find(id));
                }

                @PostMapping
                public ResponseEntity<CourseDto> create(@Valid @RequestBody CourseDto body) {
                    return ResponseEntity.status(201).body(courseService.create(body));
                }
            }
            ```

            ## Status codes worth knowing

            | Code | Means |
            |---|---|
            | 200 | fine, here is the body |
            | 201 | created something new |
            | 204 | fine, nothing to send back |
            | 400 | the request itself was wrong |
            | 401 | we do not know who you are |
            | 403 | we know, and you may not |
            | 404 | no such thing |

            ## Return DTOs, not entities

            An entity is how the database sees the data. Serialising one leaks
            the schema to clients, drags lazy relations into the response and
            ties your API shape to your table shape.
            """;

    private static final String SPRING_JPA = """
            # Persistence with Spring Data JPA

            ## An entity

            ```java
            @Entity
            @Table(name = "courses")
            public class Course {

                @Id
                @GeneratedValue(strategy = GenerationType.IDENTITY)
                private Long id;

                private String title;

                @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
                private List<Section> sections;
            }
            ```

            ## A repository

            ```java
            public interface CourseRepository extends JpaRepository<Course, Long> {
                Optional<Course> findByTitle(String title);
            }
            ```

            You write no implementation. Spring Data reads the method name and
            builds the query, so `findByTitle` becomes
            `select ... from courses where title = ?`.

            ## Two things that bite

            **The N+1 problem.** Loading 100 courses and then touching each
            one's sections issues 101 queries. A `JOIN FETCH` makes it one.

            **Lazy loading outside a transaction.** A lazy relation can only be
            read while the persistence context is open. Touch it later and you
            get a `LazyInitializationException`.
            """;

    private static final String SPRING_VALIDATION = """
            # Validation and Error Handling

            ## Validating input

            ```java
            public class CourseRequestDto {

                @NotBlank(message = "Title cannot be blank")
                private String title;

                @Size(max = 2000)
                private String description;
            }
            ```

            `@Valid` on the controller parameter makes Spring check the object
            before your method runs.

            ## Handling failures in one place

            ```java
            @RestControllerAdvice
            public class GlobalExceptionHandler {

                @ExceptionHandler(CourseNotFoundException.class)
                public ResponseEntity<String> notFound(CourseNotFoundException ex) {
                    return ResponseEntity.status(404).body(ex.getMessage());
                }
            }
            ```

            Controllers stay readable because they describe the happy path, and
            every endpoint reports the same kind of failure the same way.

            ## What to tell the caller

            Enough to fix their request, and nothing about your internals.
            "Title cannot be blank" is useful; a stack trace is a gift to an
            attacker.
            """;

    private static final String SPRING_SECURITY = """
            # Securing an API

            ## Passwords

            Never store a password. Store a hash produced by a slow, salted
            algorithm.

            ```java
            @Bean
            public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
            }
            ```

            BCrypt is deliberately slow and salts every hash, so two users with
            the same password get different hashes and brute force is expensive.

            ## Stateless authentication with JWT

            1. The user signs in once and receives a signed token
            2. Every later request carries it in `Authorization: Bearer ...`
            3. A filter checks the signature and populates the security context

            The server keeps no session, which is what lets you run several
            instances behind a load balancer.

            ## Authentication is not authorization

            Authentication answers *who are you*. Authorization answers *may you
            do this*.

            ```java
            @PreAuthorize("hasRole('TEACHER')")
            public CourseDto create(CourseRequestDto request) { ... }
            ```

            And checking the role is not enough on its own: an endpoint that
            loads a record by id must also confirm the record belongs to the
            caller, or any signed-in user can read anyone's data by guessing
            numbers.
            """;
}
