package shared;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Build-time context loaded from classpath properties.
 */
public class BuildContext {
    private final String application;
    private final String frontendJava;
    private final String backendJava;
    private final String branch;

    public BuildContext(String application, String frontendJava, String backendJava, String branch) {
        this.application = application;
        this.frontendJava = frontendJava;
        this.backendJava = backendJava;
        this.branch = branch;
    }

    public static BuildContext load() {
        Properties props = new Properties();
        InputStream in = BuildContext.class.getClassLoader().getResourceAsStream("build-context.properties");
        if (in != null) {
            try {
                props.load(in);
            } catch (IOException ignored) {
                // defaults below
            } finally {
                try {
                    in.close();
                } catch (IOException ignored) {
                    // ignore
                }
            }
        }
        return new BuildContext(
                props.getProperty("application", "Java Distributed Cache / In-Memory Computing"),
                props.getProperty("frontend.java", "8"),
                props.getProperty("backend.java", "11"),
                props.getProperty("branch", "Java_FE8_BE11"));
    }

    public String getApplication() {
        return application;
    }

    public String getFrontendJava() {
        return frontendJava;
    }

    public String getBackendJava() {
        return backendJava;
    }

    public String getBranch() {
        return branch;
    }
}
