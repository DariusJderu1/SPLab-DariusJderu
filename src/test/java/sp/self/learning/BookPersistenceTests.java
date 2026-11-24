package sp.self.learning;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import sp.self.learning.persistence.BooksRepository;
import sp.self.learning.persistence.entities.Author;
import sp.self.learning.persistence.entities.Book;
import sp.self.learning.persistence.entities.Paragraph;
import sp.self.learning.persistence.entities.Section;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bookPersistenceTests",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class BookPersistenceTests
{
    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesNewBookWithAuthorAndNestedContent()
    {
        Book book = new Book("Book");
        book.addAuthor(new Author("Author"));
        Section chapter = new Section("Chapter");
        chapter.add(new Paragraph("Paragraph"));
        book.addContent(chapter);

        Integer id = booksRepository.saveAndFlush(book).getId();
        entityManager.clear();

        Book savedBook = booksRepository.findById(id).orElseThrow();
        assertEquals("Author", savedBook.getAuthors().getFirst().getName());
        Section savedChapter = (Section) savedBook.get(0);
        assertEquals("Chapter", savedChapter.getTitle());
        assertEquals("Paragraph", ((Paragraph) savedChapter.get(0)).getText());
    }

    @Test
    void savesNewAuthorAndContentWhenMergingExistingBook()
    {
        Book book = booksRepository.saveAndFlush(new Book("Book"));
        Integer id = book.getId();
        entityManager.clear();

        book.addAuthor(new Author("New author"));
        book.addContent(new Paragraph("New paragraph"));
        booksRepository.saveAndFlush(book);
        entityManager.clear();

        Book savedBook = booksRepository.findById(id).orElseThrow();
        assertEquals("New author", savedBook.getAuthors().getFirst().getName());
        assertEquals("New paragraph", ((Paragraph) savedBook.get(0)).getText());
    }
}
