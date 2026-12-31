/*
 * A small in-memory file system model.
 *
 * Files and folders share the FileSystemNode contract. A folder can contain
 * either kind of node, which lets folders calculate recursive size and render
 * their contents without the caller needing to distinguish every child type.
 */

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

interface FileSystemNode {

    void open();

    void rename(String name);

    int size();

    String getName();
}

/* Shared name and parent handling for nodes in this in-memory tree. */
abstract class AbstractFileSystemNode implements FileSystemNode {

    private String name;
    private Folder parent;

    protected AbstractFileSystemNode(String name) {
        this.name = validateName(name);
    }

    @Override
    public final String getName() {
        return name;
    }

    @Override
    public final void rename(String newName) {
        String validatedName = validateName(newName);
        if (parent != null && parent.hasChildNamed(validatedName, this)) {
            throw new IllegalArgumentException(
                    "A node named '" + validatedName + "' already exists in " + parent.getName());
        }
        this.name = validatedName;
    }

    final Folder getParent() {
        return parent;
    }

    final void setParent(Folder parent) {
        this.parent = parent;
    }

    private static String validateName(String name) {
        Objects.requireNonNull(name, "name");
        if (name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be blank");
        }
        if (name.contains("/") || name.contains("\\")) {
            throw new IllegalArgumentException("Name cannot contain a path separator");
        }
        return name;
    }
}

class File extends AbstractFileSystemNode {

    private final int sizeInKilobytes;

    public File(String name, int sizeInKilobytes) {
        super(name);
        if (sizeInKilobytes < 0) {
            throw new IllegalArgumentException("File size cannot be negative");
        }
        this.sizeInKilobytes = sizeInKilobytes;
    }

    @Override
    public int size() {
        return sizeInKilobytes;
    }

    @Override
    public void open() {
        System.out.println("Opening file " + getName() + " (" + sizeInKilobytes + " KB)");
    }
}

class Folder extends AbstractFileSystemNode {

    private final List<FileSystemNode> children = new ArrayList<>();

    public Folder(String name) {
        super(name);
    }

    /**
     * Displays this folder and its immediate children. It does not recursively
     * open every file under the folder.
     */
    @Override
    public void open() {
        System.out.println("Contents of folder " + getName() + ":");
        if (children.isEmpty()) {
            System.out.println("  (empty)");
            return;
        }

        for (FileSystemNode child : children) {
            String kind = child instanceof Folder ? "folder" : "file";
            System.out.println("  " + kind + " " + child.getName());
        }
    }

    /** Returns this folder's total size, including all nested files. */
    @Override
    public int size() {
        int total = 0;
        for (FileSystemNode child : children) {
            total = Math.addExact(total, child.size());
        }
        return total;
    }

    /** Adds a node as a direct child of this folder. */
    public void add(FileSystemNode node) {
        Objects.requireNonNull(node, "node");
        if (!(node instanceof AbstractFileSystemNode)) {
            throw new IllegalArgumentException("Unsupported file system node implementation");
        }

        AbstractFileSystemNode child = (AbstractFileSystemNode) node;
        if (child.getParent() != null) {
            throw new IllegalArgumentException("Node already belongs to a folder; remove it first");
        }
        if (node == this) {
            throw new IllegalArgumentException("A folder cannot contain itself");
        }
        if (node instanceof Folder && ((Folder) node).contains(this)) {
            throw new IllegalArgumentException("Adding this folder would create a cycle");
        }
        if (hasChildNamed(node.getName(), null)) {
            throw new IllegalArgumentException(
                    "A node named '" + node.getName() + "' already exists in " + getName());
        }

        children.add(node);
        child.setParent(this);
    }

    /** Removes a direct child. Returns false when the node is not in this folder. */
    public boolean delete(FileSystemNode node) {
        if (node == null) {
            return false;
        }

        for (int i = 0; i < children.size(); i++) {
            if (children.get(i) == node) {
                children.remove(i);
                ((AbstractFileSystemNode) node).setParent(null);
                return true;
            }
        }
        return false;
    }

    /** Provides read-only access so callers cannot bypass add/delete rules. */
    public List<FileSystemNode> getChildren() {
        return Collections.unmodifiableList(children);
    }

    boolean hasChildNamed(String name, FileSystemNode except) {
        for (FileSystemNode child : children) {
            if (child != except && child.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    private boolean contains(FileSystemNode target) {
        if (this == target) {
            return true;
        }
        for (FileSystemNode child : children) {
            if (child == target || (child instanceof Folder && ((Folder) child).contains(target))) {
                return true;
            }
        }
        return false;
    }
}

public class FileSystem {

    public static void main(String[] args) {
        Folder root = new Folder("root");
        Folder folder1 = new Folder("folder1");
        Folder folder2 = new Folder("folder2");
        Folder folder3 = new Folder("folder3");

        root.add(folder1);
        root.add(folder2);

        folder1.add(new File("file1", 1));
        folder1.add(new File("file2", 2));

        folder2.add(folder3);
        folder2.add(new File("file3", 3));
        folder3.add(new File("file4", 4));
        folder3.add(new File("file5", 5));

        root.open();
        System.out.println("Root total size: " + root.size() + " KB");

        System.out.println("Removed folder2: " + root.delete(folder2));
        root.open();
        System.out.println("Root total size after delete: " + root.size() + " KB");
    }
}
