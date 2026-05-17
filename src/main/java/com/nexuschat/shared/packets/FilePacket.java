package com.nexuschat.shared.packets;

import com.nexuschat.shared.enums.PacketType;

/**
 * Carries file-transfer metadata and chunk data.
 * For chunk packets the {@code data} field holds Base64-encoded bytes.
 */
public class FilePacket extends Packet {

    private String transferId;   // unique ID for this transfer session
    private String sender;
    private String room;
    private String fileName;
    private long   fileSize;
    private String mimeType;
    private int    chunkIndex;
    private int    totalChunks;
    private String data;         // Base64-encoded chunk bytes

    public FilePacket() { super(); }

    public FilePacket(PacketType type) { super(type); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getTransferId()              { return transferId; }
    public void   setTransferId(String id)     { this.transferId = id; }

    public String getSender()                  { return sender; }
    public void   setSender(String s)          { this.sender = s; }

    public String getRoom()                    { return room; }
    public void   setRoom(String r)            { this.room = r; }

    public String getFileName()                { return fileName; }
    public void   setFileName(String n)        { this.fileName = n; }

    public long   getFileSize()                { return fileSize; }
    public void   setFileSize(long sz)         { this.fileSize = sz; }

    public String getMimeType()                { return mimeType; }
    public void   setMimeType(String mt)       { this.mimeType = mt; }

    public int    getChunkIndex()              { return chunkIndex; }
    public void   setChunkIndex(int i)         { this.chunkIndex = i; }

    public int    getTotalChunks()             { return totalChunks; }
    public void   setTotalChunks(int t)        { this.totalChunks = t; }

    public String getData()                    { return data; }
    public void   setData(String d)            { this.data = d; }
}
