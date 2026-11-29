import com.sun.source.util.JavacTask;
import javax.tools.*;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/** Parse-only check (syntax errors) for sources that need Minecraft on the classpath to fully compile. */
public class SyntaxCheck {
    public static void main(String[] args) throws Exception {
        JavaCompiler c = ToolProvider.getSystemJavaCompiler();
        List<File> files;
        try (Stream<Path> s = Files.walk(Path.of(args[0]))) { files = s.filter(p -> p.toString().endsWith(".java")).map(Path::toFile).collect(Collectors.toList()); }
        DiagnosticCollector<JavaFileObject> d = new DiagnosticCollector<>();
        StandardJavaFileManager fm = c.getStandardFileManager(d, null, null);
        JavacTask t = (JavacTask) c.getTask(null, fm, d, List.of("-proc:none"), null, fm.getJavaFileObjectsFromFiles(files));
        t.parse();
        long errs = d.getDiagnostics().stream().filter(x -> x.getKind() == Diagnostic.Kind.ERROR).count();
        d.getDiagnostics().forEach(x -> System.out.println(x));
        System.out.println(files.size() + " files parsed, " + errs + " syntax errors");
        System.exit(errs == 0 ? 0 : 1);
    }
}
