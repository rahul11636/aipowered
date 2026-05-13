// MongoDB initialization script
// Switch to docuai database
db = db.getSiblingDB('docuai');

// Create collections with validators
db.createCollection('users', {
  validator: {
    $jsonSchema: {
      bsonType: 'object',
      required: ['email', 'password', 'fullName'],
      properties: {
        email: { bsonType: 'string', pattern: '^[^@]+@[^@]+\\.[^@]+$' },
        password: { bsonType: 'string', minLength: 6 },
        fullName: { bsonType: 'string', minLength: 2 }
      }
    }
  }
});

// Indexes
db.users.createIndex({ email: 1 }, { unique: true });
db.users.createIndex({ createdAt: 1 });

db.createCollection('documents');
db.documents.createIndex({ userId: 1, createdAt: -1 });
db.documents.createIndex({ userId: 1, type: 1 });
db.documents.createIndex({ status: 1 });

db.createCollection('conversations');
db.conversations.createIndex({ userId: 1, updatedAt: -1 });
db.conversations.createIndex({ 'messages.id': 1 });

db.createCollection('vector_chunks');
db.vector_chunks.createIndex({ documentId: 1, chunkIndex: 1 });
db.vector_chunks.createIndex({ userId: 1 });

print('DocuAI database initialized successfully');
