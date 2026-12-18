import tkinter as tk
from tkinter import ttk, messagebox
import threading
import serial
import serial.tools.list_ports

class TwinChat:
    def __init__(self, root):
        self.root = root
        self.root.title("TwinChat")
        self.root.geometry("520x620")
        self.root.configure(bg="#f5f6fa")
        self.ser = None

        tk.Label(root, text="TwinChat", font=("Segoe UI", 23, "bold"),
                 bg="#f5f6fa", fg="#26345c").pack(pady=(16, 8))

        top = tk.Frame(root, bg="#f5f6fa")
        top.pack(fill="x", padx=16)
        self.port = tk.StringVar()
        self.ports = ttk.Combobox(top, textvariable=self.port, width=18, state="readonly")
        self.ports.pack(side="left", padx=(0, 8))
        tk.Button(top, text="تحديث المنافذ", command=self.refresh_ports).pack(side="left")
        tk.Button(top, text="اتصال", command=self.connect).pack(side="left", padx=8)

        self.status = tk.Label(root, text="اختر منفذ Bluetooth COM ثم اضغط اتصال",
                               bg="#f5f6fa", fg="#555")
        self.status.pack(pady=8)

        self.chat = tk.Text(root, wrap="word", state="disabled", font=("Segoe UI", 11),
                            bg="white", relief="flat", padx=12, pady=12)
        self.chat.pack(fill="both", expand=True, padx=16, pady=8)

        bottom = tk.Frame(root, bg="#f5f6fa")
        bottom.pack(fill="x", padx=16, pady=(4, 16))
        self.entry = tk.Entry(bottom, font=("Segoe UI", 12))
        self.entry.pack(side="left", fill="x", expand=True, ipady=8)
        self.entry.bind("<Return>", lambda event: self.send())
        tk.Button(bottom, text="إرسال", command=self.send).pack(side="left", padx=(8, 0), ipady=5)

        self.refresh_ports()
        self.root.protocol("WM_DELETE_WINDOW", self.close)

    def refresh_ports(self):
        ports = [p.device for p in serial.tools.list_ports.comports()]
        self.ports["values"] = ports
        if ports:
            self.port.set(ports[0])

    def add(self, text):
        self.chat.configure(state="normal")
        self.chat.insert("end", text + "\\n")
        self.chat.see("end")
        self.chat.configure(state="disabled")

    def connect(self):
        if not self.port.get():
            messagebox.showwarning("TwinChat", "لم يتم العثور على منفذ COM. أقرن الهاتف أولاً.")
            return
        try:
            self.ser = serial.Serial(self.port.get(), 9600, timeout=1)
            self.status.config(text="تم فتح المنفذ. افتح التطبيق على الهاتف وابدأ استقبال Bluetooth.")
            threading.Thread(target=self.receive, daemon=True).start()
        except Exception as exc:
            messagebox.showerror("TwinChat", str(exc))

    def receive(self):
        while self.ser and self.ser.is_open:
            try:
                line = self.ser.readline()
                if line:
                    message = line.decode("utf-8", errors="replace").rstrip()
                    self.root.after(0, self.add, "الهاتف: " + message)
            except Exception:
                break

    def send(self):
        message = self.entry.get().strip()
        if not message:
            return
        if not self.ser or not self.ser.is_open:
            messagebox.showwarning("TwinChat", "اتصل بالهاتف أولاً.")
            return
        try:
            self.ser.write((message + "\\n").encode("utf-8"))
            self.add("أنا: " + message)
            self.entry.delete(0, "end")
        except Exception as exc:
            messagebox.showerror("TwinChat", str(exc))

    def close(self):
        try:
            if self.ser:
                self.ser.close()
        finally:
            self.root.destroy()

if __name__ == "__main__":
    root = tk.Tk()
    TwinChat(root)
    root.mainloop()
