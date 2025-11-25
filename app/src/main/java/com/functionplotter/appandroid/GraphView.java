package com.functionplotter.appandroid;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import androidx.annotation.NonNull;
import com.functionplotter.coordinate.CoordinateSystem;
import com.functionplotter.drawing.GraphRenderer;
import com.functionplotter.parser.ExpressionParser;

public class GraphView extends View {

    private GraphRenderer renderer;
    private CoordinateSystem coordinateSystem;
    private ExpressionParser parser;

    private String currentFunction = "";

    private ScaleGestureDetector scaleGestureDetector;
    private GestureDetector gestureDetector;

    // three constructors
    public GraphView(Context context) {
        super(context);
        init(context);
    }

    public GraphView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public GraphView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        // Initialize coordinate system
        coordinateSystem = new CoordinateSystem(-10.0, 10.0, -10.0, 10.0, 0, 0);

        // Initialize GraphRenderer
        renderer = new GraphRenderer(coordinateSystem);

        // Initialize expression parser
        parser = new ExpressionParser();

        // Initialize ScaleGestureDetector
        scaleGestureDetector = new ScaleGestureDetector(context, new ScaleListener());
        gestureDetector = new GestureDetector(context, new GestureListener());
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (coordinateSystem != null) {
            coordinateSystem.setScreenSize(w, h);
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (renderer != null) {
            renderer.render(canvas, getWidth(), getHeight());
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        boolean handled = scaleGestureDetector.onTouchEvent(event);
        handled = gestureDetector.onTouchEvent(event) || handled;
        return handled || super.onTouchEvent(event);
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            float scaleFactor = detector.getScaleFactor();

            // Dampen the scale factor for smoother zooming
            scaleFactor = 1.0f + (scaleFactor - 1.0f) * 0.6f;

            // Prevent extreme scaling
            if (Float.isNaN(scaleFactor) || Float.isInfinite(scaleFactor)) {
                return false;
            }

            // Zoom from the center of the view instead of the gesture's focus point
            double centerX = coordinateSystem.screenToMathX(getWidth() / 2);
            double centerY = coordinateSystem.screenToMathY(getHeight() / 2);

            coordinateSystem.zoom(scaleFactor, centerX, centerY);
            plotFunction(currentFunction); // Replot the function with the new scale
            invalidate();
            return true;
        }
    }

    private class GestureListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDoubleTap(MotionEvent e) {
            coordinateSystem.setCoordinateRange(-10.0, 10.0, -10.0, 10.0);
            plotFunction(currentFunction);
            invalidate();
            return true;
        }

        @Override
        public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
            // Do not pan while a scaling gesture is in progress.
            if (scaleGestureDetector.isInProgress()) {
                return false;
            }
            
            // Add a damping factor to slow down panning
            double panFactor = 0.4;
            double deltaX = (distanceX / (double) getWidth()) * panFactor;
            double deltaY = (-distanceY / (double) getHeight()) * panFactor;

            coordinateSystem.pan(deltaX, deltaY);
            plotFunction(currentFunction);
            invalidate();
            return true;
        }

        @Override
        public boolean onDown(MotionEvent e) {
            return true; // Necessary for onScroll to be called
        }
    }


    /**
     * Plot function
     */
    public void plotFunction(String function) {
        this.currentFunction = function;

        if (function == null || function.trim().isEmpty()) {
            clear();
            return;
        }

        // Set to ExpressionParser
        parser.setExpression(0, function);

        if (!parser.isValid(0)) {
            renderer.clearAllFunctions();
            invalidate();
            return;
        }

        // Generate x sample points
        double start = coordinateSystem.getXMin();
        double end = coordinateSystem.getXMax();
        double step = (end - start) / 1000.0;  // High precision drawing

        double[] xValues = generateXValues(start, end, step);
        double[] yValues = parser.evaluateRange(0, xValues);

        // Set to GraphRenderer to draw
        renderer.setFunctionData(0, xValues, yValues);

        invalidate();  // Trigger redraw
    }

    /**
     * Clear image
     */
    public void clear() {
        this.currentFunction = "";
        renderer.clearAllFunctions();
        invalidate();
    }

    private double[] generateXValues(double start, double end, double step) {
        if (step <= 0 || start >= end) {
            return new double[0];
        }
        int count = (int) ((end - start) / step) + 1;
        // Avoid OutOfMemoryError
        if (count > 100000 || count < 0) {
            return new double[0];
        }
        double[] xs = new double[count];
        for (int i = 0; i < count; i++) {
            xs[i] = start + i * step;
        }
        return xs;
    }
}
