package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.text.NameInserter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NameInserterTest {

    @Test
    fun `name replaces every placeholder`() {
        assertEquals(
            "Good night, Emma. Sleep well, Emma.",
            NameInserter.apply("Good night, {name}. Sleep well, {name}.", "Emma")
        )
    }

    @Test
    fun `blank name falls back to love, lower-case mid sentence`() {
        assertEquals("Good night, love.", NameInserter.apply("Good night, {name}.", ""))
        assertEquals("Good night, love.", NameInserter.apply("Good night, {name}.", "   "))
        assertEquals("Good night, love.", NameInserter.apply("Good night, {name}.", null))
    }

    @Test
    fun `placeholder at a sentence start is capitalised`() {
        assertEquals("Love, I mean it.", NameInserter.apply("{name}, I mean it.", null))
        assertEquals("Okay. Jake, listen.", NameInserter.apply("Okay. {name}, listen.", "jake"))
        assertEquals("Wow! Love, hi.", NameInserter.apply("Wow! {name}, hi.", ""))
        assertEquals("Line one\nLove, hi.", NameInserter.apply("Line one\n{name}, hi.", ""))
        assertEquals("He said \"hi.\" Sam, really.", NameInserter.apply("He said \"hi.\" {name}, really.", "sam"))
    }

    @Test
    fun `typed name is kept as typed mid sentence`() {
        assertEquals("Hey, bae.", NameInserter.apply("Hey, {name}.", "bae"))
        assertEquals("Hey, Mary Jo.", NameInserter.apply("Hey, {name}.", "  Mary   Jo "))
    }

    @Test
    fun `clean trims, removes braces and caps length`() {
        assertEquals("Ana", NameInserter.clean("  {Ana}  "))
        val long = "A".repeat(50)
        assertEquals(NameInserter.MAX_NAME_LENGTH, NameInserter.clean(long).length)
        assertEquals("", NameInserter.clean(null))
    }

    @Test
    fun `a typed placeholder cannot survive`() {
        val out = NameInserter.apply("Hi, {name}.", "{name}")
        assertFalse(out.contains("{"))
        assertEquals("Hi, name.", out)
    }

    @Test
    fun `text without placeholder is unchanged`() {
        assertEquals("No token here.", NameInserter.apply("No token here.", "Emma"))
    }
}
