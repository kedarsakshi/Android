📦 Inventory Management App

An Android app built in Java that manages product inventory, processes customer orders, and maintains stock levels.
The app demonstrates concepts like multithreading, concurrency, notifications.

🚀 Features

📝 Place Orders by entering customer name & quantity

📦 Inventory Management (add / sell stock with locks & conditions)

🔔 Real-time Notifications (using ExecutorService & BlockingQueue)

📊 View Order Result instantly in the app

🛠️ Tech Stack

Java (Android)

ExecutorService & Callable for concurrency

ReentrantLock & Condition for thread safety

Material Components for UI (TextInputEditText, Buttons, etc.)



⚡ How It Works

User enters name & quantity → clicks "Place Order".

CustomerTask checks inventory & processes order.

Notifications are handled in background via ExecutorService.

Result is displayed in a TextView and shown as a Toast.
