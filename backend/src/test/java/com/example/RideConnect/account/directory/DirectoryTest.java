package com.example.RideConnect.account.directory;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class DirectoryTest {
  private final DirectoryStore store = mock(DirectoryStore.class);
  private final AccountDirectory directory = new AccountDirectory(store);

  @Test
  void defaultEmptyPage() {
    var page = directory.list(Map.of());
    assertThat(page.page()).isZero();
    assertThat(page.size()).isEqualTo(20);
    assertThat(page.content()).isEmpty();
    assertThat(page.last()).isTrue();
    verify(store, never()).read(any());
  }

  @Test
  void minimumSizeAndCount() {
    when(store.count()).thenReturn(2L);
    var page = directory.list(Map.of("size", List.of("1")));
    assertThat(page.totalPages()).isEqualTo(2);
    assertThat(page.last()).isFalse();
    verify(store).read(new DirectoryQuery(0, 1, DirectoryQuery.Order.NEWEST));
  }

  @Test
  void rejectsBadInputBeforeReading() {
    for (String size : List.of("0", "101", "1.1", "NaN", "")) {
      assertThatThrownBy(() -> directory.list(Map.of("size", List.of(size))))
          .isInstanceOf(InvalidDirectoryQuery.class);
    }
    verifyNoInteractions(store);
  }
}
