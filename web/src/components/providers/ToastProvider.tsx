"use client";

import { ToastContainer } from "react-toastify";

export function ToastProvider() {
  return (
    <ToastContainer
      position="top-center"
      autoClose={4000}
      hideProgressBar
      newestOnTop
      limit={3}
      aria-label="Thông báo"
    />
  );
}
