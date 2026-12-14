package io.github.fludakit.fx.cdi;

import net.rgielen.fxweaver.core.FxmlView;

import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Modifier;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import jakarta.decorator.Decorator;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.spi.AnnotatedType;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.enterprise.inject.spi.BeforeBeanDiscovery;
import jakarta.enterprise.inject.spi.Extension;
import jakarta.enterprise.inject.spi.ProcessAnnotatedType;
import jakarta.enterprise.inject.spi.WithAnnotations;
import jakarta.enterprise.inject.spi.configurator.AnnotatedTypeConfigurator;
import jakarta.interceptor.Interceptor;

/**
 * Registers controllers annotated with {@link FxmlView} as CDI beans.
 *
 * <p>{@code @FxmlView} lives in FxWeaver and names the FXML file attached to the controller.
 * It is not a CDI scope, so annotated discovery drops a class that carries only that
 * annotation. This extension adds those classes during {@link BeforeBeanDiscovery} and gives
 * them {@link Dependent} when they do not already declare a scope. A class Weld has already
 * discovered (it declares a scope or stereotype, or the archive uses discovery mode
 * {@code all}) is left to {@link ProcessAnnotatedType}, which adds {@link Dependent} only
 * when no scope is present.</p>
 */
public class FxmlViewExtension implements Extension {

    private static final String FXML_VIEW = "net/rgielen/fxweaver/core/FxmlView";

    private static final String BEANS_XML = "META-INF/beans.xml";

    /**
     * Adds concrete {@link FxmlView} types that annotated discovery did not select, and marks
     * them {@link Dependent} when they declare no scope.
     *
     * @param event       bean discovery event
     * @param beanManager container metadata
     */
    public void registerUndiscoveredControllers(@Observes BeforeBeanDiscovery event, BeanManager beanManager) {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null) {
            loader = FxmlViewExtension.class.getClassLoader();
        }
        Set<String> registered = new HashSet<>();
        for (URL beansXml : beansXmls(loader)) {
            if (!isAnnotatedDiscovery(beansXml)) {
                continue;
            }
            for (String className : fxmlViewClassNames(beansXml)) {
                if (!registered.add(className)) {
                    continue;
                }
                Class<?> type = load(loader, className);
                if (type == null || !isConcreteClass(type) || !type.isAnnotationPresent(FxmlView.class)) {
                    continue;
                }
                if (isAlreadyDiscovered(type, beanManager)) {
                    continue;
                }
                AnnotatedTypeConfigurator<?> configurator = event.addAnnotatedType(type,
                        FxmlView.class.getName() + ":" + type.getName());
                if (!declaresScope(type, beanManager)) {
                    configurator.add(Dependent.Literal.INSTANCE);
                }
            }
        }
    }

    /**
     * Gives a discovered {@link FxmlView} type {@link Dependent} when it has no scope of its own.
     *
     * @param event       annotated type event
     * @param beanManager container metadata
     */
    public <T> void registerDiscoveredControllers(
            @Observes @WithAnnotations(FxmlView.class) ProcessAnnotatedType<T> event,
            BeanManager beanManager) {
        AnnotatedType<T> annotatedType = event.getAnnotatedType();
        if (!isConcreteClass(annotatedType.getJavaClass()) || declaresScope(annotatedType, beanManager)) {
            return;
        }
        event.configureAnnotatedType().add(Dependent.Literal.INSTANCE);
    }

    private static boolean isConcreteClass(Class<?> type) {
        if (type.isInterface() || type.isAnnotation() || type.isEnum() || type.isAnonymousClass() || type.isLocalClass()) {
            return false;
        }
        if (type.isMemberClass() && !Modifier.isStatic(type.getModifiers())) {
            return false;
        }
        return !Modifier.isAbstract(type.getModifiers());
    }

    private static boolean isAlreadyDiscovered(Class<?> type, BeanManager beanManager) {
        for (Annotation annotation : type.getAnnotations()) {
            Class<? extends Annotation> annotationType = annotation.annotationType();
            if (beanManager.isScope(annotationType) || beanManager.isStereotype(annotationType)
                    || annotationType == Interceptor.class || annotationType == Decorator.class) {
                return true;
            }
        }
        return false;
    }

    private static boolean declaresScope(Class<?> type, BeanManager beanManager) {
        return declaresScope(type.getAnnotations(), beanManager, new HashSet<>());
    }

    private static boolean declaresScope(AnnotatedType<?> annotatedType, BeanManager beanManager) {
        return declaresScope(annotatedType.getAnnotations(), beanManager, new HashSet<>());
    }

    private static boolean declaresScope(Set<Annotation> annotations, BeanManager beanManager,
                                         Set<Class<? extends Annotation>> seen) {
        for (Annotation annotation : annotations) {
            if (annotationDeclaresScope(annotation.annotationType(), beanManager, seen)) {
                return true;
            }
        }
        return false;
    }

    private static boolean declaresScope(Annotation[] annotations, BeanManager beanManager,
                                         Set<Class<? extends Annotation>> seen) {
        for (Annotation annotation : annotations) {
            if (annotationDeclaresScope(annotation.annotationType(), beanManager, seen)) {
                return true;
            }
        }
        return false;
    }

    private static boolean annotationDeclaresScope(Class<? extends Annotation> annotationType, BeanManager beanManager,
                                                   Set<Class<? extends Annotation>> seen) {
        if (!seen.add(annotationType)) {
            return false;
        }
        if (beanManager.isScope(annotationType)) {
            return true;
        }
        if (!beanManager.isStereotype(annotationType)) {
            return false;
        }
        return declaresScope(annotationType.getAnnotations(), beanManager, seen);
    }

    private static Set<URL> beansXmls(ClassLoader loader) {
        try {
            Enumeration<URL> resources = loader.getResources(BEANS_XML);
            Set<URL> urls = new HashSet<>();
            while (resources.hasMoreElements()) {
                urls.add(resources.nextElement());
            }
            return urls;
        } catch (IOException e) {
            return Set.of();
        }
    }

    /**
     * Annotated discovery is the default when {@code beans.xml} does not set a mode. Archives
     * in {@code all} or {@code none} are skipped: {@code all} already delivers every type, and
     * {@code none} is not a bean archive.
     */
    private static boolean isAnnotatedDiscovery(URL beansXml) {
        try (InputStream in = beansXml.openStream()) {
            String xml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return !containsMode(xml, "all") && !containsMode(xml, "none");
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean containsMode(String xml, String mode) {
        return xml.contains("bean-discovery-mode=\"" + mode + "\"")
                || xml.contains("bean-discovery-mode='" + mode + "'");
    }

    private static Set<String> fxmlViewClassNames(URL beansXml) {
        try {
            if ("jar".equals(beansXml.getProtocol())) {
                return classNamesInJar(beansXml);
            }
            return classNamesInDirectory(beansXml);
        } catch (IOException | URISyntaxException e) {
            return Set.of();
        }
    }

    private static Set<String> classNamesInJar(URL beansXml) throws IOException {
        JarURLConnection connection = (JarURLConnection) beansXml.openConnection();
        connection.setUseCaches(false);
        Set<String> names = new HashSet<>();
        try (JarFile jar = connection.getJarFile()) {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (!isClassEntry(name)) {
                    continue;
                }
                try (InputStream in = jar.getInputStream(entry)) {
                    if (containsFxmlView(in.readAllBytes())) {
                        names.add(className(name));
                    }
                }
            }
        }
        return names;
    }

    private static Set<String> classNamesInDirectory(URL beansXml) throws IOException, URISyntaxException {
        Path beansPath = Path.of(beansXml.toURI());
        Path root = beansPath.getParent().getParent();
        if (root == null || !Files.isDirectory(root)) {
            return Set.of();
        }
        Set<String> names = new HashSet<>();
        try (Stream<Path> paths = Files.walk(root)) {
            paths.forEach(path -> {
                String relative = root.relativize(path).toString().replace('\\', '/');
                if (!isClassEntry(relative)) {
                    return;
                }
                try {
                    if (containsFxmlView(Files.readAllBytes(path))) {
                        names.add(className(relative));
                    }
                } catch (IOException e) {
                    // A class file that cannot be read is not a controller candidate.
                }
            });
        }
        return names;
    }

    private static boolean isClassEntry(String name) {
        return name.endsWith(".class")
                && !name.startsWith("META-INF/")
                && !name.endsWith("module-info.class")
                && !name.endsWith("package-info.class");
    }

    private static String className(String entryName) {
        String binary = entryName.substring(0, entryName.length() - ".class".length());
        return binary.replace('/', '.');
    }

    private static boolean containsFxmlView(byte[] classBytes) {
        byte[] marker = FXML_VIEW.getBytes(StandardCharsets.UTF_8);
        outer:
        for (int i = 0; i <= classBytes.length - marker.length; i++) {
            for (int j = 0; j < marker.length; j++) {
                if (classBytes[i + j] != marker[j]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }

    private static Class<?> load(ClassLoader loader, String className) {
        try {
            return Class.forName(className, false, loader);
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }
}
