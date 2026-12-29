/*
-> user should be able to create files & folders
-> folder can have files and folders inside it
-> user should be able to open file and folder
-> user should be able to get size of file and folder
-> user should be able to delete
-> user should be able to rename
 */

import java.util.ArrayList;
import java.util.List;

interface FileSystemNode {

    // Abhi - why we are passing FileSystemNode in arguments
    // we are not passing FileSystemNode in arguments because there is no such
    // feature that you are at
    // folder1 and calling open folder2. You will always open the folder/file on
    // which you are currently at.
    void open();

    void rename(String name);

    int size();

    String getName();

}

class File implements FileSystemNode {

    private String name;
    private int size;

    public File(String name, int size) {
        this.name = name;
        this.size = size;
    }

    public String getName() {
        return name;
    }

    public int getSize() {
        return size;
    }

    public void open() {
        System.out.println("file open" + this.name + "of size" + this.size + "KB");
    }

    public void rename(String name) {
        this.name = name;
    }

    public int size() {
        return this.size;
    }
}
/*
 * root
 * folder1
 * file1
 * file2
 * 
 * folder2
 * file3
 * folder3
 * file4
 * file5
 * folder4
 * file6
 * file7
 * 
 */

class Folder implements FileSystemNode {
    private String name;
    List<FileSystemNode> content;

    public Folder(String name) {
        this.name = name;
        this.content = new ArrayList<>();
    }

    public void open() {
        System.out.println("folder open" + this.name);
        for (FileSystemNode node : content) {
            node.open();
        }
    }

    public void rename(String name) {
        this.name = name;
    }

    public int size() {
        int size = 0;
        for (FileSystemNode node : content) {
            size = size + node.size();
        }
        System.out.println("abc" + size);
        return size;
    }

    public String getName() {
        return name;
    }

    /*
     * folder2.delete() is not logically correct.
     * root.delete(folder2) -> makes sense
     */

    void delete(FileSystemNode node) {
        content.removeIf(item -> item == node);

        // for (int i = 0; i < content.size(); i++) {
        // if (content.get(i) == node) {
        // content.remove(i);
        // return;
        // }
        // }
    }

    void add(FileSystemNode node) {
        content.add(node);
    }

}

public class FileSystem {

    public static void main(String args[]) {

        Folder root = new Folder("root");
        File file1 = new File("file1", 1);
        File file2 = new File("file2", 2);

        Folder folder1 = new Folder("folder1");

        Folder folder2 = new Folder("folder2");

        Folder folder3 = new Folder("folder3");

        File file3 = new File("file3", 3);
        File file4 = new File("file4", 4);
        File file5 = new File("file5", 5);
        File file6 = new File("file6", 6);
        File file7 = new File("file7", 7);

        root.add(folder1);
        folder1.add(file1);
        folder1.add(file2);

        root.add(folder2);
        folder2.add(folder3);
        folder2.add(file3);
        folder3.add(file4);
        folder3.add(file5);

        // root.open();
        root.delete(folder2);
        root.open();

    }
}

// File should not have delete() because a file cannot remove itself from its
// parent folder.
// - A File knows its own name and size, but not which folder contains it.
// - A Folder knows its children, so it can remove a file or subfolder from its
// collection.
// Example: To delete resume.pdf from Documents, Documents removes it from its
// children list.
//
// The file doesn't need to know how or where it is stored.
