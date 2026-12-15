/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/* Added by Plutext Pty Ltd for the docx4j FO renderer (docx4j-fo-renderer), a modified distribution derived from
 * Apache FOP 2.12: a page list read again after an edge only as far as the page breaker reads it (fop/CR-099). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * A page list read again after an edge, collected on demand (fop/CR-099, CR-096 phase 0c): the page breaker sees the
 * same elements in the same order as in a list read to its end, but the flow's children are collected only when a
 * read reaches past what is exposed. Its source collects them, applies the passes an eager list gets, and exposes the
 * elements that no later child can change (the settled frontier, CR-099 §11); at the list's end it completes the
 * list as {@link AbstractBreaker.BlockSequence#endSequence(Position)} completes an eager one.
 *
 * <p>The elements are held in a field of this class: the {@link ArrayList} storage it inherits stays empty, so an
 * access path not overridden here reads an empty list and fails at once, rather than reading a short list
 * silently. {@link #size()} never reports the end before the list has ended: while it is open, it exposes at least
 * one element beyond the highest index read.</p>
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class OnDemandBlockSequence extends AbstractBreaker.BlockSequence {

    private static final long serialVersionUID = 1L;

    /** Where the elements come from. */
    interface Source {
        /**
         * Exposes more of the list, or completes it: it must do one or the other.
         * @param list the list to expose to
         */
        void pull(OnDemandBlockSequence list);

        /** @return the elements collected so far, as collected, before the passes (their boxes are the list's) */
        List<ListElement> collected();

        /**
         * @param lm a layout manager of the flow
         * @return whether the flow child it lies in comes after the last one collected, the list still open
         */
        boolean liesBeyondCollected(LayoutManager lm);
    }

    private final transient List<ListElement> elements = new ArrayList<ListElement>();
    private final transient Source source;
    private boolean complete;
    private boolean abandoned;
    private int maxRead = -1;
    private int headInserted;
    private int nextSequenceStartsOn;

    /**
     * @param startOn the kind of page the list starts on, as for a {@link AbstractBreaker.BlockSequence}
     * @param displayAlign the display-align
     * @param source where the elements come from
     */
    OnDemandBlockSequence(int startOn, int displayAlign, Source source) {
        super(startOn, displayAlign);
        this.source = source;
        this.nextSequenceStartsOn = startOn;
    }

    // ------------------------------------------------------------------ the source's side

    /** @param more elements the source has settled, appended to those exposed */
    void expose(List<ListElement> more) {
        elements.addAll(more);
    }

    /**
     * The list has ended: what the source exposed last is its end, terminator included.
     * @param ignoreAtEnd the elements at the end to ignore, as {@link AbstractBreaker.BlockSequence} counts them
     * @param startsOn where the next list starts, from the list's end (its forced break's class)
     */
    void markComplete(int ignoreAtEnd, int startsOn) {
        this.ignoreAtEnd = ignoreAtEnd;
        this.nextSequenceStartsOn = startsOn;
        this.complete = true;
    }

    /** No read may pull any more: the flow has been read again from elsewhere since (a new list was begun). */
    void abandon() {
        abandoned = !complete;
    }

    /** @return whether the list has ended, every element exposed */
    boolean isComplete() {
        return complete;
    }

    /** @return the elements exposed so far, without pulling */
    int exposedSize() {
        return elements.size();
    }

    /**
     * @param index an index below {@link #exposedSize()}
     * @return the element there, without pulling
     */
    ListElement exposedGet(int index) {
        return elements.get(index);
    }

    /** @return the elements inserted at the head by the breaking algorithm (fop/CR-063's recovery penalty) */
    int headInserted() {
        return headInserted;
    }

    /** @return where the next list starts, once this one has ended (its forced break's class), else where it began */
    int getNextSequenceStartsOn() {
        return nextSequenceStartsOn;
    }

    /** @return where the elements come from */
    Source source() {
        return source;
    }

    /** Pulls once, the list still open. */
    void pullOnce() {
        if (!complete) {
            pull();
        }
    }

    /** Pulls until the list has ended. */
    void complete() {
        while (!complete) {
            pull();
        }
    }

    /** Pulls until something is exposed, or the list has ended. */
    void prime() {
        while (!complete && elements.isEmpty()) {
            pull();
        }
    }

    private void pull() {
        if (abandoned) {
            throw new IllegalStateException("fop/CR-099: a page list read on demand was read past what it had"
                    + " exposed after the flow was read again from elsewhere");
        }
        int before = elements.size();
        source.pull(this);
        if (!complete && elements.size() == before) {
            throw new IllegalStateException("fop/CR-099: a pull exposed nothing and did not complete the list");
        }
    }

    private void ensure(int index) {
        while (!complete && elements.size() <= index) {
            pull();
        }
    }

    // ------------------------------------------------------------------ the list's surface

    /** {@inheritDoc} At least one element beyond the highest index read, while the list is open. */
    @Override
    public int size() {
        if (!complete) {
            ensure(maxRead + 1);
        }
        return elements.size();
    }

    /** {@inheritDoc} */
    @Override
    public boolean isEmpty() {
        ensure(0);
        return elements.isEmpty();
    }

    /** {@inheritDoc} */
    @Override
    public ListElement get(int index) {
        ensure(index);
        ListElement e = elements.get(index);
        if (index > maxRead) {
            maxRead = index;
        }
        return e;
    }

    /** {@inheritDoc} */
    @Override
    public ListElement getElement(int index) {
        if (index < 0) {
            return null;
        }
        ensure(index);
        return index < elements.size() ? get(index) : null;
    }

    /** {@inheritDoc} The list's true last element: the list is completed first. */
    @Override
    public ListElement getLast() {
        complete();
        return elements.isEmpty() ? null : get(elements.size() - 1);
    }

    /** {@inheritDoc} */
    @Override
    public ListElement removeLast() {
        complete();
        return elements.isEmpty() ? null : elements.remove(elements.size() - 1);
    }

    /** {@inheritDoc} */
    @Override
    protected int getFirstBoxIndex(int startIndex) {
        if (startIndex >= 0) {
            ensure(startIndex);
        }
        return super.getFirstBoxIndex(startIndex);
    }

    /** {@inheritDoc} */
    @Override
    public Object set(int index, Object element) {
        ensure(index);
        return elements.set(index, (ListElement) element);
    }

    /** {@inheritDoc} */
    @Override
    public boolean add(Object element) {
        return elements.add((ListElement) element);
    }

    /** {@inheritDoc} Only at the head (the breaking algorithm's recovery penalty, fop/CR-063). */
    @Override
    public void add(int index, Object element) {
        if (index != 0) {
            throw new UnsupportedOperationException("fop/CR-099: insertion at " + index);
        }
        elements.add(0, (ListElement) element);
        headInserted++;
        if (maxRead >= 0) {
            maxRead++;
        }
    }

    /** {@inheritDoc} */
    @Override
    public boolean addAll(Collection c) {
        return elements.addAll(c);
    }

    /** {@inheritDoc} */
    @Override
    public boolean addAll(int index, Collection c) {
        throw new UnsupportedOperationException("fop/CR-099: addAll at " + index);
    }

    /** {@inheritDoc} Only of what is exposed, and only once the list has ended. */
    @Override
    public ListElement remove(int index) {
        complete();
        return elements.remove(index);
    }

    /** {@inheritDoc} */
    @Override
    public boolean remove(Object o) {
        throw new UnsupportedOperationException("fop/CR-099: remove(Object)");
    }

    /** {@inheritDoc} */
    @Override
    public void clear() {
        elements.clear();
    }

    /** {@inheritDoc} Of the elements read: an argument is always one. */
    @Override
    public int indexOf(Object o) {
        return elements.indexOf(o);
    }

    /** {@inheritDoc} */
    @Override
    public int lastIndexOf(Object o) {
        return elements.lastIndexOf(o);
    }

    /** {@inheritDoc} */
    @Override
    public boolean contains(Object o) {
        return elements.contains(o);
    }

    /** {@inheritDoc} */
    @Override
    public List<ListElement> subList(int fromIndex, int toIndex) {
        if (toIndex > 0) {
            ensure(toIndex - 1);
            if (toIndex - 1 > maxRead) {
                maxRead = toIndex - 1;
            }
        }
        return elements.subList(fromIndex, toIndex);
    }

    /** {@inheritDoc} The whole list: completed first. */
    @Override
    public Object[] toArray() {
        complete();
        return elements.toArray();
    }

    /** {@inheritDoc} The whole list: completed first. */
    @Override
    public Object[] toArray(Object[] a) {
        complete();
        return elements.toArray(a);
    }

    /** {@inheritDoc} The whole list: completed first. */
    @Override
    public void forEach(Consumer action) {
        complete();
        elements.forEach(action);
    }

    /** {@inheritDoc} The whole list: completed first. */
    @Override
    public Spliterator spliterator() {
        complete();
        return elements.spliterator();
    }

    /** {@inheritDoc} */
    @Override
    public boolean removeIf(Predicate filter) {
        throw new UnsupportedOperationException("fop/CR-099: removeIf");
    }

    /** {@inheritDoc} */
    @Override
    public void replaceAll(UnaryOperator operator) {
        throw new UnsupportedOperationException("fop/CR-099: replaceAll");
    }

    /** {@inheritDoc} */
    @Override
    public void sort(Comparator c) {
        throw new UnsupportedOperationException("fop/CR-099: sort");
    }

    /** {@inheritDoc} */
    @Override
    public boolean removeAll(Collection c) {
        throw new UnsupportedOperationException("fop/CR-099: removeAll");
    }

    /** {@inheritDoc} */
    @Override
    public boolean retainAll(Collection c) {
        throw new UnsupportedOperationException("fop/CR-099: retainAll");
    }

    /** {@inheritDoc} */
    @Override
    public boolean containsAll(Collection c) {
        throw new UnsupportedOperationException("fop/CR-099: containsAll");
    }

    /** {@inheritDoc} */
    @Override
    public Object clone() {
        throw new UnsupportedOperationException("fop/CR-099: clone");
    }

    /** {@inheritDoc} By identity: a list read on demand is never equal to another. */
    @Override
    public boolean equals(Object o) {
        return this == o;
    }

    /** {@inheritDoc} */
    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "<OnDemandBlockSequence exposed=" + elements.size() + " complete=" + complete + ">";
    }

    /** {@inheritDoc} The completion of an eager list does not apply: the source completes this one. */
    @Override
    public KnuthSequence endSequence(Position breakPosition) {
        throw new UnsupportedOperationException("fop/CR-099: endSequence");
    }

    /** {@inheritDoc} */
    @Override
    public AbstractBreaker.BlockSequence endBlockSequence(Position breakPosition) {
        throw new UnsupportedOperationException("fop/CR-099: endBlockSequence");
    }

    /** {@inheritDoc} */
    @Override
    public Iterator<ListElement> iterator() {
        return new Itr(0);
    }

    /** {@inheritDoc} */
    @Override
    public ListIterator<ListElement> listIterator() {
        return new Itr(0);
    }

    /** {@inheritDoc} */
    @Override
    public ListIterator<ListElement> listIterator(int index) {
        if (index > 0) {
            ensure(index - 1);
        }
        return new Itr(index);
    }

    /** An iterator through {@link #get(int)} and {@link #size()}, so that it pulls as the list's own reads do. */
    private final class Itr implements ListIterator<ListElement> {

        private int cursor;
        private int lastRet = -1;

        Itr(int index) {
            this.cursor = index;
        }

        public boolean hasNext() {
            if (cursor < elements.size()) {
                return true;
            }
            ensure(cursor);
            return cursor < elements.size();
        }

        public ListElement next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            ListElement e = get(cursor);
            lastRet = cursor++;
            return e;
        }

        public boolean hasPrevious() {
            return cursor > 0;
        }

        public ListElement previous() {
            if (cursor <= 0) {
                throw new NoSuchElementException();
            }
            cursor--;
            lastRet = cursor;
            return get(cursor);
        }

        public int nextIndex() {
            return cursor;
        }

        public int previousIndex() {
            return cursor - 1;
        }

        public void remove() {
            if (lastRet < 0) {
                throw new IllegalStateException();
            }
            OnDemandBlockSequence.this.remove(lastRet);
            if (lastRet < cursor) {
                cursor--;
            }
            lastRet = -1;
        }

        public void set(ListElement e) {
            if (lastRet < 0) {
                throw new IllegalStateException();
            }
            OnDemandBlockSequence.this.set(lastRet, e);
        }

        public void add(ListElement e) {
            if (cursor != 0) {
                throw new ConcurrentModificationException("fop/CR-099: insertion at " + cursor);
            }
            OnDemandBlockSequence.this.add(0, e);
            cursor++;
            lastRet = -1;
        }
    }
}
