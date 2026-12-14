package com.vishal.library.model;

/** Broad shelf a title belongs to. */
public enum BookKind {
    BOOK("Book"),
    ACADEMIC("Academic"),
    MANGA("Manga"),
    MANHWA("Manhwa");

    private final String label;

    BookKind(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
