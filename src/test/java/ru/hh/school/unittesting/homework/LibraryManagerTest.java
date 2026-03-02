package ru.hh.school.unittesting.homework;


import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class LibraryManagerTest {

  @Mock
  UserService userService;

  @Mock
  NotificationService notificationService;

  @InjectMocks
  LibraryManager libraryManager;

  @BeforeEach
  void setUpEach() {
    libraryManager.addBook("book1", 10);
  }

  @Test
  void testAddBook() {
    libraryManager.addBook("book2", 3);
    int booksPresent = libraryManager.getAvailableCopies("book2");
    assertEquals(3, booksPresent);
  }

  @Test
  void testAddBookMultipleTimes() {
    libraryManager.addBook("book1", 1);
    assertEquals(11, libraryManager.getAvailableCopies("book1"));
    libraryManager.addBook("book1", 3);
    assertEquals(14, libraryManager.getAvailableCopies("book1"));
    libraryManager.addBook("book1", 8);
    assertEquals(22, libraryManager.getAvailableCopies("book1"));
  }

  @ParameterizedTest
  @CsvSource({
      "book1, 10",
      "book2, 0"
  })
  void testGetAvailableCopies(String bookId, int expectedAmount) {
    assertEquals(expectedAmount, libraryManager.getAvailableCopies(bookId));
  }

  @Test
  void testBorrowBookSuccess() {
    when(userService.isUserActive(anyString())).thenReturn(true);
    boolean borrowResult = libraryManager.borrowBook("book1", "user1");
    int copiesRemainder = libraryManager.getAvailableCopies("book1");
    assertTrue(borrowResult);
    assertEquals(9, copiesRemainder);

    verify(notificationService).notifyUser("user1", "You have borrowed the book: book1");
  }

  @Test
  void testBorrowBookFailWhenUserInactive() {
    when(userService.isUserActive(anyString())).thenReturn(false);
    boolean borrowResult = libraryManager.borrowBook("book1", "user1");
    int copiesRemainder = libraryManager.getAvailableCopies("book1");
    assertFalse(borrowResult);
    assertEquals(10, copiesRemainder);

    verify(notificationService).notifyUser("user1", "Your account is not active.");
  }

  @Test
  void testBorrowBookFailWhenNotEnoughBooks() {
    when(userService.isUserActive(anyString())).thenReturn(true);
    boolean borrowResult = libraryManager.borrowBook("book2", "user1");
    int copiesRemainder = libraryManager.getAvailableCopies("book2");
    assertFalse(borrowResult);
    assertEquals(0, copiesRemainder);
  }

  @Test
  void testReturnBookSuccess() {
    when(userService.isUserActive(anyString())).thenReturn(true);
    libraryManager.borrowBook("book1", "user1");
    boolean returnResult = libraryManager.returnBook("book1", "user1");
    int copiesRemainder = libraryManager.getAvailableCopies("book1");

    assertTrue(returnResult);
    assertEquals(10, copiesRemainder);

    verify(notificationService).notifyUser("user1", "You have returned the book: book1");
  }

  @Test
  void testReturnBookFailWhenBookWasNotBorrowed() {
    boolean returnResult = libraryManager.returnBook("book1", "user1");
    int copiesRemainder = libraryManager.getAvailableCopies("book1");

    assertFalse(returnResult);
    assertEquals(10, copiesRemainder);
  }

  @Test
  void testReturnBookFailWhenUserDoNotHaveABook() {
    when(userService.isUserActive(anyString())).thenReturn(true);
    libraryManager.borrowBook("book1", "user1");
    boolean returnResult = libraryManager.returnBook("book1", "user2");
    int copiesRemainder = libraryManager.getAvailableCopies("book1");

    assertFalse(returnResult);
    assertEquals(9, copiesRemainder);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource
  void testCalculateDynamicLateFee(
      int overdueDays,
      boolean isBestseller,
      boolean isPremiumMember,
      double expectedFee
  ) {
    double calculatedFee = libraryManager.calculateDynamicLateFee(overdueDays, isBestseller, isPremiumMember);

    assertEquals(expectedFee, calculatedFee);
  }

  private static Stream<Arguments> testCalculateDynamicLateFee() {
    return Stream.of(
        Arguments.argumentSet("With ten overdue days", 10, false, false, 5),
        Arguments.argumentSet("With zero overdue days", 0, false, false, 0),
        Arguments.argumentSet("With bestseller", 10, true, false, 7.5),
        Arguments.argumentSet("With premium", 10, false, true, 4),
        Arguments.argumentSet("With bestseller and premium", 10, true, true, 6)
    );
  }

  @Test
  void testCalculateDynamicLateFeePositiveThrowsExceptionIfOverdueDaysIsNegative() {
    var exception = assertThrows(
        IllegalArgumentException.class,
        () -> libraryManager.calculateDynamicLateFee(-1, false, false)
    );
    assertEquals("Overdue days cannot be negative.", exception.getMessage());
  }
}
