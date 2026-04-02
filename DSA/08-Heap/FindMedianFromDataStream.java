/*
 * PROBLEM: Find Median from Data Stream (LeetCode #295) — Hard
 * Design a data structure that supports:
 *   - addNum(int num): Add an integer from the data stream.
 *   - findMedian(): Return the median of all elements so far.
 *
 * BRUTE FORCE: Store all numbers in a list, sort on every findMedian() call.
 * O(N log N) per query, O(N) space.
 *
 * OPTIMAL APPROACH — Two Heaps:
 *   - maxHeap (lower half): stores the smaller half, top = largest of lower half.
 *   - minHeap (upper half): stores the larger half, top = smallest of upper half.
 *   - Invariant: maxHeap.size() == minHeap.size() OR maxHeap.size() == minHeap.size() + 1
 *   - addNum: Add to maxHeap first, then balance.
 *   - findMedian: If sizes equal → average of both tops. Else → top of maxHeap.
 *   Time: O(log N) per addNum, O(1) per findMedian. Space: O(N).
 *
 * DRY RUN:
 *   addNum(1): maxHeap=[1], minHeap=[]       → median = 1
 *   addNum(2): maxHeap=[1], minHeap=[2]      → median = (1+2)/2 = 1.5
 *   addNum(3): maxHeap=[2,1], minHeap=[3]    → wait, rebalance
 *     - Add 3 to maxHeap → [3,1], move top(3) to minHeap → maxHeap=[1], minHeap=[2,3]
 *     - maxHeap smaller? → move top of minHeap back → maxHeap=[2,1], minHeap=[3]
 *     → median = 2
 *   addNum(4): maxHeap=[2,1], minHeap=[3,4]  → median = (2+3)/2 = 2.5
 *
 * EDGE CASES:
 *   - Single element → median is that element
 *   - Two elements → median is average
 *   - All same elements → median is that element
 *   - Negative numbers → works the same
 *   - Alternating large/small → heaps rebalance correctly
 *
 * INTERVIEW TIPS:
 *   - Draw the two heaps visually — interviewers love diagrams for this problem.
 *   - Emphasize the invariant: maxHeap can have at most 1 more element than minHeap.
 *   - Follow-up: If all numbers are in [0,100], use counting sort / bucket approach.
 *   - Follow-up: If 99% of numbers are in [0,100], handle outliers separately.
 */

import java.util.Collections;
import java.util.PriorityQueue;

public class FindMedianFromDataStream {

    // WHY: maxHeap stores lower half — we need quick access to the largest of the small numbers
    private PriorityQueue<Integer> maxHeap;
    // WHY: minHeap stores upper half — we need quick access to the smallest of the large numbers
    private PriorityQueue<Integer> minHeap;

    public FindMedianFromDataStream() {
        maxHeap = new PriorityQueue<>(Collections.reverseOrder());
        minHeap = new PriorityQueue<>();
    }

    public void addNum(int num) {
        // WHY: Always add to maxHeap first, then rebalance
        maxHeap.offer(num);

        // WHY: Ensure every element in maxHeap <= every element in minHeap
        // Move the largest from maxHeap to minHeap
        minHeap.offer(maxHeap.poll());

        // INTERVIEW TIP: Rebalance — maxHeap should be equal or one larger than minHeap
        if (minHeap.size() > maxHeap.size()) {
            maxHeap.offer(minHeap.poll());
        }
    }

    public double findMedian() {
        // WHY: If maxHeap has more elements, it holds the middle element
        if (maxHeap.size() > minHeap.size()) {
            return maxHeap.peek();
        }
        // INTERVIEW TIP: Even count → average of the two middle elements
        return (maxHeap.peek() + minHeap.peek()) / 2.0;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard stream
        FindMedianFromDataStream mf1 = new FindMedianFromDataStream();
        mf1.addNum(1);
        System.out.println("After [1]: " + mf1.findMedian());           // 1.0
        mf1.addNum(2);
        System.out.println("After [1,2]: " + mf1.findMedian());         // 1.5
        mf1.addNum(3);
        System.out.println("After [1,2,3]: " + mf1.findMedian());       // 2.0
        mf1.addNum(4);
        System.out.println("After [1,2,3,4]: " + mf1.findMedian());     // 2.5
        mf1.addNum(5);
        System.out.println("After [1,2,3,4,5]: " + mf1.findMedian());   // 3.0

        // Test 2: Reverse order
        FindMedianFromDataStream mf2 = new FindMedianFromDataStream();
        mf2.addNum(5);
        mf2.addNum(4);
        mf2.addNum(3);
        mf2.addNum(2);
        mf2.addNum(1);
        System.out.println("Reverse [5,4,3,2,1]: " + mf2.findMedian()); // 3.0

        // Test 3: All same
        FindMedianFromDataStream mf3 = new FindMedianFromDataStream();
        mf3.addNum(7);
        mf3.addNum(7);
        mf3.addNum(7);
        System.out.println("All same [7,7,7]: " + mf3.findMedian());    // 7.0

        // Test 4: Negative numbers
        FindMedianFromDataStream mf4 = new FindMedianFromDataStream();
        mf4.addNum(-5);
        mf4.addNum(-3);
        mf4.addNum(-1);
        mf4.addNum(0);
        System.out.println("Negatives [-5,-3,-1,0]: " + mf4.findMedian()); // -2.0

        // Test 5: Single element
        FindMedianFromDataStream mf5 = new FindMedianFromDataStream();
        mf5.addNum(42);
        System.out.println("Single [42]: " + mf5.findMedian());         // 42.0

        // Test 6: Two elements
        FindMedianFromDataStream mf6 = new FindMedianFromDataStream();
        mf6.addNum(1);
        mf6.addNum(10);
        System.out.println("Two [1,10]: " + mf6.findMedian());          // 5.5
    }
}
