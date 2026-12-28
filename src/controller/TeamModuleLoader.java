package controller;

import java.io.*;
import java.net.*;
import java.nio.file.*;

/** Keeps the published module's original class and image namespace separate. */
final class TeamModuleLoader extends URLClassLoader {
    private final Path temporaryJar;

    private TeamModuleLoader(URL url, Path temporaryJar) {
        super(new URL[]{url}, TeamModuleLoader.class.getClassLoader());
        this.temporaryJar = temporaryJar;
    }

    static TeamModuleLoader fromFile(Path jar) throws IOException {
        return new TeamModuleLoader(jar.toUri().toURL(), null);
    }

    static TeamModuleLoader open(String module) throws IOException {
        String resource = "/dashboard_modules/" + module + ".jar";
        URL url = TeamModuleLoader.class.getResource(resource);
        if (url == null) throw new FileNotFoundException(resource);
        if ("file".equals(url.getProtocol())) {
            return new TeamModuleLoader(url, null);
        }
        Path extracted = Files.createTempFile("resqdesk-" + module + "-", ".jar");
        try (InputStream stream = url.openStream()) {
            Files.copy(stream, extracted, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            Files.deleteIfExists(extracted);
            throw ex;
        }
        extracted.toFile().deleteOnExit();
        return new TeamModuleLoader(extracted.toUri().toURL(), extracted);
    }

    @Override
    protected synchronized Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        // Shared JDBC configuration and Java/Swing classes are always taken from the parent.
        if (name.startsWith("view.") || name.startsWith("controller.")
                || name.startsWith("dao.") || name.startsWith("model.")) {
            Class<?> type = findLoadedClass(name);
            if (type == null) type = findClass(name);
            if (resolve) resolveClass(type);
            return type;
        }
        return super.loadClass(name, resolve);
    }

    @Override
    public URL getResource(String name) {
        // Never substitute a same-named image from the Dashboard or another branch.
        if (name.startsWith("images/")) return findResource(name);
        return super.getResource(name);
    }

    @Override
    public void close() throws IOException {
        super.close();
        if (temporaryJar != null) Files.deleteIfExists(temporaryJar);
    }
}