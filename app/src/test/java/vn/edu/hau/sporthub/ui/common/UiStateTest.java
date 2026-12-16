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
    }

    @Test
    public void successCarriesData() {
        UiState<Integer> s = UiState.success(42);
        assertEquals(UiState.Status.SUCCESS, s.status);
        assertEquals(Integer.valueOf(42), s.data);
    }

    @Test
    public void errorCarriesStringResourceNotText() {
        // Thông báo lỗi là id chuỗi trong strings.xml để luôn có bản tiếng Anh (lint kiểm tra được)
        int someStringRes = 0x7f120001;
        UiState<Integer> s = UiState.error(someStringRes);
        assertEquals(UiState.Status.ERROR, s.status);
        assertEquals(someStringRes, s.messageRes);
        assertNull(s.data);
    }

    @Test
    public void nonErrorStatesHaveNoMessage() {
        assertEquals(0, UiState.<String>loading().messageRes);
        assertEquals(0, UiState.success("x").messageRes);
    }
}
