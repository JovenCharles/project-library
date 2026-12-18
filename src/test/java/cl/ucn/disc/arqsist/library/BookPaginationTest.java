/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */

package cl.ucn.disc.arqsist.library;

import cl.ucn.disc.arqsist.library.dao.BookDao;
import cl.ucn.disc.arqsist.library.db.Database;
import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.service.BookService;
import cl.ucn.disc.arqsist.library.service.Page;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookPaginationTest {

    @Test
    void paginationReturnsExpectedPagesAndValidatesInput() throws Exception {
        Database db = new Database("jdbc:sqlite::memory:");

        BookDao bookDao = new BookDao(db.connectionSource());
        BookService service = new BookService(bookDao);

        for (int i = 1; i <= 25; i++) {
            Book book = new Book(
                    "Book " + i,
                    "Author " + i,
                    "ISBN-" + i,
                    1
            );

            service.create(book);
        }

        Page<Book> firstPage = service.listPage(1, 10);

        assertEquals(10, firstPage.items().size());
        assertEquals(1, firstPage.page());
        assertEquals(10, firstPage.size());
        assertEquals(25, firstPage.total());

        assertEquals(
                1,
                firstPage.items().getFirst().getId()
        );

        assertEquals(
                10,
                firstPage.items().getLast().getId()
        );

        Page<Book> secondPage = service.listPage(2, 10);

        assertEquals(10, secondPage.items().size());

        assertEquals(
                11,
                secondPage.items().getFirst().getId()
        );

        assertEquals(
                20,
                secondPage.items().getLast().getId()
        );

        Page<Book> lastPage = service.listPage(3, 10);

        assertEquals(5, lastPage.items().size());

        assertEquals(
                21,
                lastPage.items().getFirst().getId()
        );

        assertEquals(
                25,
                lastPage.items().getLast().getId()
        );

        assertEquals(25, lastPage.total());

        Page<Book> afterLastPage =
                service.listPage(4, 10);

        assertTrue(afterLastPage.items().isEmpty());
        assertEquals(25, afterLastPage.total());

        assertThrows(
                IllegalArgumentException.class,
                () -> service.listPage(0, 10)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.listPage(1, 0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.listPage(1, 101)
        );
    }
}