package vn.edu.hau.sporthub.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class UiStateTest {

    @Test
    public void loadingHasNoDataAndNoMessage() {
        UiState<String> s = UiState.loading();
        assertEquals(UiState.Status.LOADING, s.status);
        assertNull(s.data);
        assertNull(s.message);
    }

    @Test
    public void successCarriesData() {
        UiState<Integer> s = UiState.success(42);
        assertEquals(UiState.Status.SUCCESS, s.status);
        assertEquals(Integer.valueOf(42), s.data);
    }

    @Test
    public void errorCarriesMessage() {
        UiState<Integer> s = UiState.error("Mất kết nối");
        assertEquals(UiState.Status.ERROR, s.status);
        assertEquals("Mất kết nối", s.message);
        assertNull(s.data);
    }
}
