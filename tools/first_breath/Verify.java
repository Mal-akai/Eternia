import java.nio.file.*;
import java.util.*;
import javax.tools.*;
import com.sun.source.util.JavacTask;
class Verify {
    public static void main(String[] args) throws Exception {
        var compiler = ToolProvider.getSystemJavaCompiler();
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        try (var fm = compiler.getStandardFileManager(diagnostics, null, null)) {
            ((JavacTask)compiler.getTask(null, fm, diagnostics, null, null, fm.getJavaFileObjects(args))).parse();
            if (!diagnostics.getDiagnostics().isEmpty()) throw new AssertionError(diagnostics.getDiagnostics());
        }
        System.out.println(args.length+" Java sources parsed");
    }
}
