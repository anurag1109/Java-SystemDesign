
import java.util.ArrayList;
import java.util.List;

/*
-> user should be able to create files & folders
-> folder can have files and folders inside it
-> user should be able to open file and folder
-> user should be able to get size of file and folder
-> user should be able to delete
-> user should be able to rename
 */

// I'll start with files and folders as nodes in a tree. Both support opening, renaming, and size. 
// Folders can contain nodes, so size is recursive. I'm assuming an in-memory, single-user system. 
// Before extending it, I'd clarify path operations, duplicate-name rules, permissions, 
// and what opening or deleting should mean.

public class ParentAwareFileSystem {

    // A good way to discover an interface is to ask:
    // What operations should work on more than one kind of object?

    // Your requirements say both files and folders can be opened, renamed, and have
    // their size checked. Those shared actions suggest a common contract:
    interface Node {
        String getName();

        void rename(String newName);

        int size();

        void open();

        void setParent(Folder parent);

        // for self delete
        boolean delete();
    }

    static class File implements Node {
        private String name;
        private final int sizeInKb;
        private Folder parent;

        File(String name, int sizeInKb) {
            this.name = name;
            this.sizeInKb = sizeInKb;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public void rename(String newName) {
            name = newName;
        }

        @Override
        public int size() {
            return sizeInKb;
        }

        @Override
        public void open() {
            System.out.println("Opening file: " + this.getName() + " (" + sizeInKb + " KB)");
        }

        public void setParent(Folder parent) {
            this.parent = parent;
        }

        // self delete
        public boolean delete() {
            // return parent.children.remove(this);
            // or
            return parent.delete(this);
        }
    }

    static class Folder implements Node {
        private String name;
        private final List<Node> children = new ArrayList<>();
        private Folder parent;

        Folder(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public void rename(String newName) {
            name = newName;
        }

        @Override
        public int size() {
            int total = 0;
            for (Node child : children) {
                total += child.size();
                // This is recursion: folders delegate the size calculation down the tree ie it
                // call the size method present in folder class => recursive calling,
                // and files provide the base value
            }
            return total;
        }

        @Override
        public void open() {
            System.out.println("Opening folder: " + name);
            if (children.isEmpty()) {
                System.out.println("  (empty)");
                return;
            }

            for (Node child : children) {
                System.out.println("  " + child.getName());
            }
        }

        void add(Node child) {
            children.add(child);
            // this is paremnt here
            child.setParent(this);
        }

        public void setParent(Folder parent) {
            this.parent = parent;
        }

        // self delete
        public boolean delete() {
            // return parent.children.remove(this);
            // or
            return parent != null && parent.delete(this);
        }

        // delete any child node
        // at the end the self delete method of file and folder is also calling this
        // delete method only passing self as child in argument
        boolean delete(Node child) {
            return children.remove(child);
        }

    }

    public static void main(String[] args) {
        Folder root = new Folder("root");
        Folder documents = new Folder("documents");
        File resume = new File("resume.pdf", 120);
        File notes = new File("notes.txt", 8);
        File src = new File("src.txt", 45);

        root.add(documents);
        root.add(src);
        documents.add(resume);
        documents.add(notes);

        root.open();
        documents.open();
        System.out.println("Documents size: " + documents.size() + " KB");

        documents.rename("work");
        documents.delete(notes);// child delete
        src.delete();// self delete
        root.open();
        documents.open();
        System.out.println("Work folder size after deleting notes: " + root.size() + " KB");
    }
}

// delete is on Folder, not a shared property because deletion here means remove
// a child from its parent folder.

// A file knows its own name and size, but it doesn’t know which folder contains
// it. A folder owns the list of its children, so it can remove one:
// documents.delete(resume);
// The Node interface contains actions that both files and folders support:
// open, rename, and size. A file can’t remove children, so delete isn’t a
// shared capability.

// You could put a delete method on Node if you meant “delete this node from
// wherever it lives,” but then each node would need to know its parent. That’s
// a different design with more coupling.
