/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */

package cl.ucn.disc.arqsist.library.service;

import cl.ucn.disc.arqsist.library.dao.BookDao;
import cl.ucn.disc.arqsist.library.model.Book;

/**
 * Provides operations related to books and their inventory.
 */
public final class BookService {

    /**
     * DAO used to access book data.
     */
    private final BookDao dao;

    /**
     * Creates the book service.
     *
     * @param dao the book DAO
     */
    public BookService(BookDao dao) {
        this.dao = dao;
    }

    /**
     * Returns one page of books.
     *
     * @param page page number, starting at 1
     * @param size number of books per page
     * @return the requested page
     * @throws IllegalArgumentException if page or size is invalid
     */
    public Page<Book> listPage(int page, int size) {
        if (page < 1) {
            throw new IllegalArgumentException("page must be >= 1");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "size must be between 1 and 100"
            );
        }

        long total = dao.count();
        long offset = (long) (page - 1) * size;

        return new Page<>(
                dao.listPage(offset, size),
                page,
                size,
                total
        );
    }

    /**
     * Finds a book by its identifier.
     *
     * @param id the book identifier
     * @return the book, or null if it does not exist
     */
    public Book findById(int id) {
        return dao.findById(id);
    }

    /**
     * Creates a new book and initializes its available copies.
     *
     * @param book the book to create
     * @return the created book
     */
    public Book create(Book book) {
        book.setAvailableCopies(book.getTotalCopies());
        dao.create(book);
        return book;
    }

    /**
     * Borrows one available copy of a book.
     *
     * @param bookId the book identifier
     * @throws NotFoundException if the book does not exist
     * @throws IllegalStateException if the book has no available copies
     */
    public void borrow(int bookId) {
        Book book = dao.findById(bookId);

        if (book == null) {
            throw new NotFoundException("Book not found: " + bookId);
        }

        if (book.getAvailableCopies() <= 0) {
            throw new IllegalStateException(
                    "No available copies of book " + bookId
            );
        }

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        dao.update(book);
    }

    /**
     * Returns one copy of a book to the available inventory.
     *
     * @param bookId the book identifier
     * @throws NotFoundException if the book does not exist
     */
    public void returnCopy(int bookId) {
        Book book = dao.findById(bookId);

        if (book == null) {
            throw new NotFoundException("Book not found: " + bookId);
        }

        book.setAvailableCopies(book.getAvailableCopies() + 1);
        dao.update(book);
    }
}