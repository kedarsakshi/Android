package com.example.inventorymanagement;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class MainActivity extends AppCompatActivity {
    TextInputEditText name, quantity;
    Button placeOrder;
    TextView getresult;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        name = findViewById(R.id.name);
        quantity = findViewById(R.id.quantity);
        placeOrder = findViewById(R.id.button);
        getresult=findViewById(R.id.getresulttv);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Inventory inventory = new Inventory(10, MainActivity.this);
        BlockingQueue<String> notification = new LinkedBlockingQueue<>();
        ExecutorService executor = Executors.newFixedThreadPool(5);

        executor.submit(new Notification(notification, MainActivity.this));

        placeOrder.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String customername = name.getText().toString().trim();
                String qtyStr = quantity.getText().toString().trim();

                //Check for empty values first
                if (customername.isEmpty() || qtyStr.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Enter all the details to place order", Toast.LENGTH_SHORT).show();
                    return;
                }

                Integer customerQuantity;
                try {


                    customerQuantity = Integer.parseInt(qtyStr);
                } catch (NumberFormatException e) {
                    Toast.makeText(MainActivity.this, "Please enter a valid number", Toast.LENGTH_SHORT).show();
                    return;
                }

                Future<String> result = executor.submit(
                        new CustomerTask(customername, customerQuantity, notification, inventory)
                );


                executor.execute(() -> {
                    try {
                        String taskResult = result.get(); // waits for Callable to finish
                        runOnUiThread(() -> getresult.setText(taskResult));
                        Thread.sleep(2000);
                        inventory.addStock(10);
                       // update TextView on UI thread
                    } catch (Exception e) {
                       Thread.currentThread().interrupt();

                    }

                });

            }

        });

    }
}

class Inventory {
    private Integer stock;
    private final Lock lock = new ReentrantLock();
    private final Condition sufficientStock = lock.newCondition();
    private final Context context;

    Inventory(Integer initialstock, Context context) {
        this.context = context;
        this.stock = initialstock;
    }

    public void addStock(Integer quantity) {
        lock.lock();
        try {
            stock += quantity;
            String msg = "New stock added: " + quantity + " | Total stock: " + stock;

            runOnUiThreadSafe(() ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            );

            sufficientStock.signalAll();
        } finally {
            lock.unlock();
        }
    }

    public void sell(String customer, Integer quantity) throws InterruptedException {
        lock.lock();
        try {
            if (stock < quantity) {
                String msg = customer + " is waiting... needed: " + quantity + ", available: " + stock;

                runOnUiThreadSafe(() ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                );

                sufficientStock.await();
            } else {
                stock -= quantity;
                String msg = customer + " bought: " + quantity + " | Remaining stock: " + stock;

                runOnUiThreadSafe(() ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                );
            }
        } finally {
            lock.unlock();
        }
    }

    public Integer getStock() {
        return stock;
    }

    private void runOnUiThreadSafe(Runnable task) {
        if (context instanceof AppCompatActivity) {
            ((AppCompatActivity) context).runOnUiThread(task);
        } else {
            task.run();
        }
    }
}

class CustomerTask implements Callable<String> {
    private final Inventory inventory;
    private final BlockingQueue<String> notification;
    private final Integer quantity;
    private final String name;

    CustomerTask(String name, Integer quantity, BlockingQueue<String> notification, Inventory inventory) {
        this.name = name;
        this.quantity = quantity;
        this.notification = notification;
        this.inventory = inventory;
    }

    public String call() throws Exception {
        inventory.sell(name, quantity);
        String msg = "📩 Notification: " + name + " successfully purchased " + quantity;
        notification.put(msg);
        return msg;
    }
}

class Notification implements Runnable {
    private final BlockingQueue<String> notification;
    private final Context context;

    Notification(BlockingQueue<String> notification, Context context) {
        this.notification = notification;
        this.context = context;
    }

    public void run() {
        try {
            while (true) {
                String msg = notification.take();
                String sentmsg = "Notification sent: " + msg;

                // Run Toast on UI thread safely
                if (context instanceof AppCompatActivity) {
                    ((AppCompatActivity) context).runOnUiThread(() ->
                            Toast.makeText(context, sentmsg, Toast.LENGTH_SHORT).show()
                    );
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (context instanceof AppCompatActivity) {
                ((AppCompatActivity) context).runOnUiThread(() ->
                        Toast.makeText(context, "Notification service stopped", Toast.LENGTH_SHORT).show()
                );
            }
        }
    }
}
