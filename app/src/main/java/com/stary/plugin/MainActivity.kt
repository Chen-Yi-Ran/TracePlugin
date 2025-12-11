package com.stary.plugin

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.annotations.MethodTimeCost


class MainActivity :AppCompatActivity() {


    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val method = TestMethod()
        method.test()

        TimeCache.putStartTime("1","2")
//        TimeCache.printlnTime("11","112")

        //BBB().bMethod()
        AAA().aMethod()
        method3()
    }


    @MethodTimeCost
    private fun method3() {
        Thread(){
            Thread.sleep(1000);
        }.start()

    }

    private fun method2() {
        Thread.sleep(300);
    }

    private fun method1() {
        Thread.sleep(500);

    }



}